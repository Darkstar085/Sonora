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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sipun.sonora.R
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.domain.Song
import com.sipun.sonora.player.PlayerController
import com.sipun.sonora.player.PlayerState
import com.sipun.sonora.ui.components.SongMoreButton
import com.sipun.sonora.ui.theme.BrushScriptFont
import com.sipun.sonora.ui.theme.LocalAccentBrush
import com.sipun.sonora.ui.theme.classifyWindowLayout
import com.sipun.sonora.ui.theme.rememberAlphaHairlineColor

@Composable
internal fun Overview(
    songs: List<Song>,
    favoriteCount: Int,
    playlistCount: Int,
    currentSongId: Long?,
    playerState: PlayerState,
    player: PlayerController,
    preferences: SonoraPreferences,
    open: () -> Unit,
    openAlbum: (String) -> Unit,
    openArtist: (String) -> Unit,
    onNavigateToTab: (Int) -> Unit,
) {
    val albumCount = remember(songs) { songs.map { it.album.trim().lowercase() }.distinct().size }
    val artistCount = remember(songs) { songs.map { it.artist.trim().lowercase() }.distinct().size }
    val recentlyAdded =
        remember(songs) { songs.sortedWith(compareByDescending<Song> { it.dateAddedSeconds }.thenByDescending { it.id }) }
    val songsById = remember(songs) { songs.associateBy(Song::id) }
    val historyIds by preferences.listeningHistoryIdsFlow.collectAsStateWithLifecycle()
    val listeningHistory = remember(historyIds, songsById) {
        historyIds.mapNotNull(songsById::get).take(6)
    }

    val nowPlayingSong = playerState.currentSong
    val listState = rememberLazyListState()
    val recentRowState = rememberLazyListState()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val layout = classifyWindowLayout(maxWidth, maxHeight)

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Top),
        ) {
            if (layout.useTwoPane) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1.15f)) {
                            LibraryLottieCard(
                                songCount = songs.size,
                                nowPlayingSong = nowPlayingSong,
                                state = playerState,
                                player = player,
                                onOpenNowPlaying = open,
                                onPlayAll = { player.playQueueShuffled(songs) },
                            )
                        }
                        Box(Modifier.weight(0.85f)) {
                            OverviewStatsGridCard(
                                songCount = songs.size,
                                albumCount = albumCount,
                                artistCount = artistCount,
                                favoriteCount = favoriteCount,
                                playlistCount = playlistCount,
                                onNavigateToTab = onNavigateToTab,
                            )
                        }
                    }
                }
            } else {
                item {
                    LibraryLottieCard(
                        songCount = songs.size,
                        nowPlayingSong = nowPlayingSong,
                        state = playerState,
                        player = player,
                        onOpenNowPlaying = open,
                        onPlayAll = { player.playQueueShuffled(songs) },
                        compactControls = layout.isNarrowCompact,
                    )
                }
                item {
                    OverviewStatsRowCard(
                        songCount = songs.size,
                        albumCount = albumCount,
                        artistCount = artistCount,
                        favoriteCount = favoriteCount,
                        playlistCount = playlistCount,
                        onNavigateToTab = onNavigateToTab,
                    )
                }
            }

            item {
                Text(
                    stringResource(R.string.recently_added),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = BrushScriptFont,
                        fontSize = 22.sp,
                        lineHeight = 30.sp
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                val recentCardWidth = if (layout.useExpandedTwoPane) 204.dp else 188.dp
                LazyRow(
                    state = recentRowState,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 10.dp),
                ) {
                    items(recentlyAdded.take(10), key = { it.id }) { song ->
                        Card(
                            onClick = { player.playQueue(songs, songs.indexOf(song)); open() },
                            modifier = Modifier.width(recentCardWidth),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(0.85.dp, rememberAlphaHairlineColor()),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Box {
                                    Artwork(
                                        song,
                                        Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(16.dp)),
                                    )
                                    SongMoreButton(
                                        song = song,
                                        preferences = preferences,
                                        playerController = player,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f))
                                            .border(0.75.dp, rememberAlphaHairlineColor(), CircleShape),
                                        onOpenAlbum = openAlbum,
                                        onOpenArtist = openArtist,
                                    )
                                    FilledIconButton(
                                        onClick = {
                                            player.playQueue(songs, songs.indexOf(song))
                                            open()
                                        },
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(LocalAccentBrush.current),
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = Color.Transparent,
                                            contentColor = Color.White,
                                        ),
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = stringResource(R.string.playback_play),
                                            modifier = Modifier.size(24.dp),
                                            tint = Color.White,
                                        )
                                    }
                                }
                                Text(
                                    song.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 10.dp),
                                )
                                Text(
                                    song.artist,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (listeningHistory.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.continue_listening),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = BrushScriptFont,
                            fontSize = 22.sp,
                            lineHeight = 30.sp
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.size(8.dp))
                    if (layout.useTwoPane) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            listeningHistory.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    pair.forEach { song ->
                                        Card(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(20.dp),
                                            border = BorderStroke(0.85.dp, rememberAlphaHairlineColor()),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            ),
                                        ) {
                                            ContinueListeningItemRow(
                                                song = song,
                                                currentSongId = currentSongId,
                                                playerState = playerState,
                                                preferences = preferences,
                                                onPlay = { resumePos ->
                                                    player.playQueue(
                                                        songs,
                                                        songs.indexOf(song),
                                                        resumePos
                                                    )
                                                    open()
                                                },
                                            )
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(0.85.dp, rememberAlphaHairlineColor()),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                        ) {
                            Column {
                                listeningHistory.take(5).forEachIndexed { index, song ->
                                    ContinueListeningItemRow(
                                        song = song,
                                        currentSongId = currentSongId,
                                        playerState = playerState,
                                        preferences = preferences,
                                        onPlay = { resumePos ->
                                            player.playQueue(songs, songs.indexOf(song), resumePos)
                                            open()
                                        },
                                    )
                                    if (index < listeningHistory.take(5).lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewStatsRowCard(
    songCount: Int,
    albumCount: Int,
    artistCount: Int,
    favoriteCount: Int,
    playlistCount: Int,
    onNavigateToTab: (Int) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(0.85.dp, rememberAlphaHairlineColor()),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OverviewMetric(
                stringResource(R.string.tab_songs),
                songCount,
                Modifier.weight(1f),
                Icons.Default.MusicNote,
                onClick = { onNavigateToTab(1) },
            )
            OverviewMetricDivider()
            OverviewMetric(
                stringResource(R.string.tab_albums),
                albumCount,
                Modifier.weight(1f),
                Icons.Default.Album,
                onClick = { onNavigateToTab(2) },
            )
            OverviewMetricDivider()
            OverviewMetric(
                stringResource(R.string.tab_artists),
                artistCount,
                Modifier.weight(1f),
                Icons.Default.Person,
                onClick = { onNavigateToTab(3) },
            )
            OverviewMetricDivider()
            OverviewMetric(
                stringResource(R.string.tab_favorites),
                favoriteCount,
                Modifier.weight(1f),
                Icons.Default.Favorite,
                onClick = { onNavigateToTab(4) },
            )
            OverviewMetricDivider()
            OverviewMetric(
                stringResource(R.string.tab_playlists),
                playlistCount,
                Modifier.weight(1f),
                Icons.AutoMirrored.Filled.PlaylistPlay,
                onClick = { onNavigateToTab(5) },
            )
        }
    }
}

@Composable
private fun OverviewStatsGridCard(
    songCount: Int,
    albumCount: Int,
    artistCount: Int,
    favoriteCount: Int,
    playlistCount: Int,
    onNavigateToTab: (Int) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(0.85.dp, rememberAlphaHairlineColor()),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OverviewMetric(
                    stringResource(R.string.tab_songs),
                    songCount,
                    Modifier.weight(1f),
                    Icons.Default.MusicNote,
                    onClick = { onNavigateToTab(1) },
                )
                OverviewMetricDivider()
                OverviewMetric(
                    stringResource(R.string.tab_albums),
                    albumCount,
                    Modifier.weight(1f),
                    Icons.Default.Album,
                    onClick = { onNavigateToTab(2) },
                )
                OverviewMetricDivider()
                OverviewMetric(
                    stringResource(R.string.tab_artists),
                    artistCount,
                    Modifier.weight(1f),
                    Icons.Default.Person,
                    onClick = { onNavigateToTab(3) },
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OverviewMetric(
                    stringResource(R.string.tab_favorites),
                    favoriteCount,
                    Modifier.weight(1f),
                    Icons.Default.Favorite,
                    onClick = { onNavigateToTab(4) },
                )
                OverviewMetricDivider()
                OverviewMetric(
                    stringResource(R.string.tab_playlists),
                    playlistCount,
                    Modifier.weight(1f),
                    Icons.AutoMirrored.Filled.PlaylistPlay,
                    onClick = { onNavigateToTab(5) },
                )
            }
        }
    }
}

@Composable
private fun ContinueListeningItemRow(
    song: Song,
    currentSongId: Long?,
    playerState: PlayerState,
    preferences: SonoraPreferences,
    onPlay: (Long) -> Unit,
) {
    val isCurrentSong = song.id == currentSongId
    val durationMs = if (isCurrentSong) playerState.durationMs else song.durationMs
    val positionMs = if (isCurrentSong) {
        playerState.positionMs
    } else {
        preferences.lastPlayedPositionMs(song.id)
    }
    val resumePositionMs = if (
        positionMs > 0L && (durationMs <= 0L || positionMs < durationMs - 2_000L)
    ) {
        positionMs
    } else {
        0L
    }
    val progress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Card(
        onClick = { onPlay(resumePositionMs) },
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Artwork(
                song,
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Column(
                Modifier
                    .padding(start = 12.dp)
                    .weight(1f),
            ) {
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
                Spacer(Modifier.height(7.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                        ),
                ) {
                    if (progress > 0f) {
                        Box(
                            Modifier
                                .fillMaxWidth(progress)
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(LocalAccentBrush.current),
                        )
                    }
                }
            }
            FilledIconButton(
                onClick = { onPlay(resumePositionMs) },
                modifier = Modifier
                    .padding(start = 10.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(LocalAccentBrush.current),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                ),
            ) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.playback_play),
                    modifier = Modifier.size(26.dp),
                    tint = Color.White,
                )
            }
        }
    }
}

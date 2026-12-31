@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.sipun.sonora.feature.home

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sipun.sonora.R
import com.sipun.sonora.data.media.AndroidMusicRepository
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.domain.Song
import com.sipun.sonora.player.PlayerController
import com.sipun.sonora.ui.components.SonoraMiniPlayer
import com.sipun.sonora.ui.components.SonoraSearchBar
import com.sipun.sonora.ui.components.SongIndexRailPopupState
import com.sipun.sonora.ui.components.SongIndexTeardropPopupHost
import com.sipun.sonora.ui.theme.BrushScriptFont
import com.sipun.sonora.ui.theme.LocalAccentBrush
import com.sipun.sonora.ui.theme.accentGradientTint
import com.sipun.sonora.ui.theme.classifyWindowLayout
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val tabs = listOf(
    R.string.tab_overview,
    R.string.tab_songs,
    R.string.tab_albums,
    R.string.tab_artists,
    R.string.tab_favorites,
    R.string.tab_playlists,
)

private val tabIcons = listOf(
    Icons.Default.Home,
    Icons.Default.MusicNote,
    Icons.Default.Album,
    Icons.Default.Person,
    Icons.Default.Favorite,
    Icons.AutoMirrored.Filled.PlaylistPlay,
)

@Composable
fun HomeScreen(
    playerController: PlayerController,
    onOpenNowPlaying: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
) {
    val context = LocalContext.current
    val metadataRefreshVersion by AndroidMusicRepository.refreshVersion.collectAsStateWithLifecycle()
    val repository = remember(context, metadataRefreshVersion) { AndroidMusicRepository(context) }
    val preferences = remember(context) { SonoraPreferences(context) }
    var query by rememberSaveable { mutableStateOf("") }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    val favoriteIds by preferences.favoriteIdsFlow.collectAsStateWithLifecycle()
    val playlists by preferences.playlistsFlow.collectAsStateWithLifecycle()
    val playerState by playerController.state.collectAsStateWithLifecycle()
    val permissionErrorText = stringResource(R.string.home_permission_error)
    val genericLoadErrorText = stringResource(R.string.home_load_error)

    LaunchedEffect(metadataRefreshVersion) {
        repository.invalidateCache()
        isLoading = true
        loadError = null
        try {
            songs = repository.songs()
        } catch (error: CancellationException) {
            throw error
        } catch (_: SecurityException) {
            loadError = permissionErrorText
        } catch (error: Exception) {
            loadError = error.message ?: genericLoadErrorText
        } finally {
            isLoading = false
        }
    }

    val filtered = remember(songs, query) {
        songs.filter {
            query.isBlank() ||
                    it.title.contains(query, true) ||
                    it.artist.contains(query, true) ||
                    it.album.contains(query, true)
        }
    }
    val filteredFavorites = remember(songs, favoriteIds, query) {
        songs.filter {
            it.id in favoriteIds && (
                    query.isBlank() ||
                            it.title.contains(query, true) ||
                            it.artist.contains(query, true) ||
                            it.album.contains(query, true)
                    )
        }
    }
    val filteredPlaylists = remember(playlists, query) {
        playlists.filter {
            query.isBlank() || it.name.contains(query, true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Column {
                        Text(
                            stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = BrushScriptFont,
                                fontSize = 34.sp,
                                lineHeight = 40.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            stringResource(R.string.home_tagline),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = BrushScriptFont,
                                fontSize = 16.sp,
                                lineHeight = 22.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = AndroidMusicRepository::notifyMetadataChanged,
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.action_refresh_library),
                            modifier = Modifier.accentGradientTint(),
                        )
                    }
                    IconButton(
                        onClick = {
                            searchActive = !searchActive
                            if (searchActive && pagerState.currentPage == 0) {
                                scope.launch { pagerState.animateScrollToPage(1) }
                            } else if (!searchActive) {
                                query = ""
                            }
                        },
                    ) {
                        Icon(
                            if (searchActive) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = stringResource(
                                if (searchActive) R.string.action_close_search else R.string.action_search_music
                            ),
                            modifier = Modifier.accentGradientTint(),
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            Icons.Default.Settings,
                            stringResource(R.string.action_settings),
                            modifier = Modifier.accentGradientTint()
                        )
                    }
                },
            )
        },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            val layout = classifyWindowLayout(maxWidth, maxHeight)
            val useRail = layout.useNavRail

            Row(Modifier.fillMaxSize()) {
                if (useRail) {
                    HomeNavigationRail(
                        currentPage = pagerState.currentPage,
                        compactHeight = layout.isShortHeight,
                        onSelectPage = { index ->
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                    )
                }

                val homeBackdrop = io.github.itshedimisawi.vitro.rememberGlassBackdrop()
                val railPopupState = remember { SongIndexRailPopupState() }
                LaunchedEffect(pagerState.currentPage) {
                    if (pagerState.currentPage != 1) railPopupState.hide()
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    com.sipun.sonora.ui.theme.SonoraBackdropBox(
                        backdrop = homeBackdrop,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = if (layout.useExpandedTwoPane) 24.dp else 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (searchActive) {
                            SonoraSearchBar(
                                value = query,
                                onValueChange = { query = it },
                                modifier = Modifier
                                    .widthIn(max = 640.dp)
                                    .padding(bottom = 8.dp),
                            )
                        }

                        if (!useRail) {
                            HomeTopTabStrip(
                                currentPage = pagerState.currentPage,
                                onSelectPage = { index ->
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                },
                            )
                            Spacer(Modifier.height(if (pagerState.currentPage == 1) 8.dp else 16.dp))
                        } else {
                            Spacer(Modifier.height(8.dp))
                        }

                        HomeTabContent(
                            isLoading = isLoading,
                            loadError = loadError,
                            songs = songs,
                            filtered = filtered,
                            filteredFavorites = filteredFavorites,
                            filteredPlaylists = filteredPlaylists,
                            query = query,
                            favoriteCount = favoriteIds.size,
                            playlistCount = playlists.size,
                            pagerState = pagerState,
                            playerController = playerController,
                            playerState = playerState,
                            preferences = preferences,
                            onOpenNowPlaying = onOpenNowPlaying,
                            onOpenAlbum = onOpenAlbum,
                            onOpenArtist = onOpenArtist,
                            onOpenPlaylist = onOpenPlaylist,
                            onNavigateToTab = { targetPage ->
                                scope.launch { pagerState.animateScrollToPage(targetPage) }
                            },
                            onRefreshSongs = {
                                scope.launch {
                                    repository.invalidateCache()
                                    songs = repository.songs()
                                }
                            },
                            railPopupState = railPopupState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(2f),
                    ) {
                        androidx.compose.runtime.CompositionLocalProvider(
                            com.sipun.sonora.ui.theme.LocalGlassBackdrop provides homeBackdrop,
                            com.sipun.sonora.ui.theme.LocalInsideGlassBackdrop provides false,
                        ) {
                            SongIndexTeardropPopupHost(
                                state = railPopupState,
                                modifier = Modifier.fillMaxSize(),
                            )
                            androidx.compose.animation.AnimatedVisibility(
                                visible = pagerState.currentPage != 0 && playerState.currentSong != null,
                                enter = fadeIn() + slideInVertically { it / 2 },
                                exit = fadeOut() + slideOutVertically { it / 2 },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(bottom = 10.dp),
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    SonoraMiniPlayer(
                                        playerController = playerController,
                                        onOpenNowPlaying = onOpenNowPlaying,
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

@Composable
private fun HomeTopTabStrip(
    currentPage: Int,
    onSelectPage: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { index, label ->
            val selected = currentPage == index

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = { onSelectPage(index) },
                ) {
                    Icon(
                        imageVector = tabIcons[index],
                        contentDescription = stringResource(label),
                        tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = if (selected) Modifier.accentGradientTint() else Modifier,
                    )
                }

                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(
                            brush = if (selected) {
                                LocalAccentBrush.current
                            } else {
                                SolidColor(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                            }
                        ),
                )
            }
        }
    }
}

@Composable
private fun HomeNavigationRail(
    currentPage: Int,
    compactHeight: Boolean,
    onSelectPage: (Int) -> Unit,
) {
    if (compactHeight) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(68.dp)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 4.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            tabs.forEachIndexed { index, labelRes ->
                val selected = currentPage == index
                val label = stringResource(labelRes)
                IconButton(
                    onClick = { onSelectPage(index) },
                    modifier = Modifier
                        .size(width = 52.dp, height = 38.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            else Color.Transparent
                        ),
                ) {
                    Icon(
                        imageVector = tabIcons[index],
                        contentDescription = label,
                        tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = if (selected) Modifier.accentGradientTint() else Modifier,
                    )
                }
            }
        }
    } else {
        NavigationRail(
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 4.dp, end = 4.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                tabs.forEachIndexed { index, labelRes ->
                    val selected = currentPage == index
                    val label = stringResource(labelRes)
                    NavigationRailItem(
                        selected = selected,
                        onClick = { onSelectPage(index) },
                        icon = {
                            Icon(
                                imageVector = tabIcons[index],
                                contentDescription = null,
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = if (selected) Modifier.accentGradientTint() else Modifier,
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        alwaysShowLabel = true,
                        colors = NavigationRailItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTabContent(
    isLoading: Boolean,
    loadError: String?,
    songs: List<Song>,
    filtered: List<Song>,
    filteredFavorites: List<Song>,
    filteredPlaylists: List<com.sipun.sonora.data.preferences.SonoraPlaylist>,
    query: String,
    favoriteCount: Int,
    playlistCount: Int,
    pagerState: PagerState,
    playerController: PlayerController,
    playerState: com.sipun.sonora.player.PlayerState,
    preferences: SonoraPreferences,
    onOpenNowPlaying: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onNavigateToTab: (Int) -> Unit,
    onRefreshSongs: () -> Unit,
    railPopupState: SongIndexRailPopupState,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (loadError != null) {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    stringResource(R.string.home_load_title),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    loadError,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        } else if (songs.isEmpty()) {
            EmptyLibraryState()
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                when (page) {
                    0 -> Overview(
                        songs,
                        favoriteCount,
                        playlistCount,
                        playerState.currentSong?.id,
                        playerState,
                        playerController,
                        preferences,
                        onOpenNowPlaying,
                        onOpenAlbum,
                        onOpenArtist,
                        onNavigateToTab = onNavigateToTab,
                    )

                    1 -> if (filtered.isEmpty() && query.isNotBlank()) EmptySearchState(query)
                    else SongList(
                        filtered,
                        playerController,
                        preferences,
                        onOpenNowPlaying,
                        onOpenAlbum,
                        onOpenArtist,
                        onChanged = onRefreshSongs,
                        railPopupState = railPopupState,
                    )

                    2 -> if (filtered.isEmpty() && query.isNotBlank()) EmptySearchState(query)
                    else AlbumList(filtered, onOpenAlbum)

                    3 -> if (filtered.isEmpty() && query.isNotBlank()) EmptySearchState(query)
                    else ArtistList(filtered, onOpenArtist)

                    4 -> if (filteredFavorites.isEmpty() && query.isNotBlank()) EmptySearchState(
                        query
                    )
                    else FavoriteList(
                        filteredFavorites,
                        playerController,
                        preferences,
                        onOpenNowPlaying,
                        onOpenAlbum,
                        onOpenArtist,
                    ) {}

                    else -> if (filteredPlaylists.isEmpty() && query.isNotBlank()) EmptySearchState(
                        query
                    )
                    else PlaylistList(
                        filteredPlaylists,
                        onOpenPlaylist,
                        onRefresh = {},
                        preferences = preferences,
                    )
                }
            }
        }
    }
}

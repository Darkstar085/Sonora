@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.sipun.sonora.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.sipun.sonora.R
import com.sipun.sonora.data.media.AndroidMusicRepository
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.domain.Song
import com.sipun.sonora.feature.sorting.SongSortOption
import com.sipun.sonora.feature.sorting.SongSortScope
import com.sipun.sonora.player.ArtworkLoader
import com.sipun.sonora.player.PlayerController
import com.sipun.sonora.ui.theme.GlassOverlayHost
import com.sipun.sonora.ui.theme.LocalGlassBackdrop
import com.sipun.sonora.ui.theme.LocalGlassOverlayHost
import com.sipun.sonora.ui.theme.LocalInsideGlassBackdrop
import com.sipun.sonora.ui.theme.SonoraBackdropBox
import com.sipun.sonora.ui.theme.classifyWindowLayout
import com.sipun.sonora.ui.theme.extractDominantColor
import com.sipun.sonora.ui.theme.isDarkUi
import com.sipun.sonora.ui.theme.sonoraGlassSurface
import io.github.itshedimisawi.vitro.rememberGlassBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun CollectionDetailScreen(
    topBarTitle: String,
    emptyText: String,
    heroTitle: String,
    heroMeta: String,
    circularArtwork: Boolean,
    artworkContentDescription: String?,
    songs: List<Song>,
    sortedSongs: List<Song>,
    isLoading: Boolean,
    currentSongId: Long?,
    isPlaying: Boolean,
    sortScope: SongSortScope,
    sortOption: SongSortOption,
    onSortOptionSelected: (SongSortOption) -> Unit,
    trackSubtitle: (Song) -> String,
    trackActions: SongActionConfig,
    preferences: SonoraPreferences,
    playerController: PlayerController,
    onBack: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenAlbum: (String) -> Unit = {},
    onOpenArtist: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val isDark = isDarkUi()
    val leadSong = sortedSongs.firstOrNull()
    var dominantColor by remember(leadSong?.id) { mutableStateOf<Color?>(null) }

    LaunchedEffect(leadSong?.id, leadSong?.uri, leadSong?.albumArtUri) {
        dominantColor = if (leadSong == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                val loader = ArtworkLoader(context.applicationContext)
                val bytes = loader.extractEmbeddedArtwork(leadSong.uri.toUri())
                    ?: leadSong.albumArtUri?.let { artUri ->
                        runCatching {
                            context.contentResolver.openInputStream(artUri.toUri())?.use { it.readBytes() }
                        }.getOrNull()
                    }
                extractDominantColor(bytes)
            }
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val targetGlow = dominantColor ?: Color.Transparent
    val animatedGlow by animateColorAsState(
        targetValue = targetGlow,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "collection_hero_glow",
    )
    val backdrop = rememberGlassBackdrop()
    val overlayHost = remember { GlassOverlayHost() }

    CompositionLocalProvider(
        LocalGlassBackdrop provides backdrop,
        LocalInsideGlassBackdrop provides false,
        LocalGlassOverlayHost provides overlayHost,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SonoraBackdropBox(
                backdrop = backdrop,
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(backgroundColor),
                )
                if (animatedGlow.alpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to animatedGlow.copy(alpha = if (isDark) 0.34f else 0.22f),
                                    0.38f to animatedGlow.copy(alpha = if (isDark) 0.14f else 0.09f),
                                    0.72f to Color.Transparent,
                                    1.0f to Color.Transparent,
                                ),
                            ),
                    )
                }
                Scaffold(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent,
                                scrolledContainerColor = Color.Transparent,
                                titleContentColor = MaterialTheme.colorScheme.onBackground,
                            ),
                            title = {
                                Text(
                                    text = topBarTitle,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 12.dp),
                                )
                            },
                            navigationIcon = {
                                SonoraBackButton(onClick = onBack)
                            },
                        )
                    },
                ) { padding ->
                    when {
                        isLoading -> {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .padding(padding),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        songs.isEmpty() -> {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .padding(padding),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    emptyText,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        else -> {
                            val listState = rememberLazyListState()
                            val heroHeader: @Composable (Dp) -> Unit = { maxArtSize ->
                                CollectionHeroHeader(
                                    song = sortedSongs.first(),
                                    title = heroTitle,
                                    metaText = heroMeta,
                                    circularArtwork = circularArtwork,
                                    artworkContentDescription = artworkContentDescription,
                                    maxArtSize = maxArtSize,
                                    sortedSongs = sortedSongs,
                                    playerController = playerController,
                                    onOpenNowPlaying = onOpenNowPlaying,
                                    sortScope = sortScope,
                                    sortOption = sortOption,
                                    onSortOptionSelected = onSortOptionSelected,
                                )
                            }
                            val groupedSongsCard: @Composable () -> Unit = {
                                CollectionSongsGroupCard(
                                    songs = sortedSongs,
                                    currentSongId = currentSongId,
                                    isPlaying = isPlaying,
                                    subtitleFor = trackSubtitle,
                                    actions = trackActions,
                                    preferences = preferences,
                                    playerController = playerController,
                                    onPlay = { index ->
                                        playerController.playQueue(sortedSongs, index)
                                        onOpenNowPlaying()
                                    },
                                    onOpenAlbum = onOpenAlbum,
                                    onOpenArtist = onOpenArtist,
                                )
                            }

                            BoxWithConstraints(
                                Modifier
                                    .fillMaxSize()
                                    .padding(padding),
                            ) {
                                val layout = classifyWindowLayout(maxWidth, maxHeight)
                                val maxArtWidth = if (layout.isShortHeight) 168.dp else 196.dp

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
                                            heroHeader(maxArtWidth)
                                        }
                                        LazyColumn(
                                            state = listState,
                                            modifier = Modifier
                                                .weight(0.62f)
                                                .fillMaxHeight(),
                                            contentPadding = PaddingValues(top = 12.dp, bottom = 132.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            item {
                                                Text(
                                                    stringResource(R.string.tab_songs),
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 4.dp),
                                                )
                                            }
                                            item { groupedSongsCard() }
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
                                                top = 8.dp,
                                                end = 16.dp,
                                                bottom = 132.dp,
                                            ),
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            item { heroHeader(maxArtWidth) }
                                            item {
                                                Text(
                                                    stringResource(R.string.tab_songs),
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(start = 6.dp, top = 8.dp),
                                                )
                                            }
                                            item { groupedSongsCard() }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            overlayHost.content?.invoke()
        }
    }
}

@Composable
private fun CollectionHeroHeader(
    song: Song,
    title: String,
    metaText: String,
    circularArtwork: Boolean,
    artworkContentDescription: String?,
    maxArtSize: Dp,
    sortedSongs: List<Song>,
    playerController: PlayerController,
    onOpenNowPlaying: () -> Unit,
    sortScope: SongSortScope,
    sortOption: SongSortOption,
    onSortOptionSelected: (SongSortOption) -> Unit,
) {
    val artShape = if (circularArtwork) CircleShape else RoundedCornerShape(26.dp)
    val isDark = isDarkUi()
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .widthIn(max = maxArtSize)
                .fillMaxWidth(0.56f)
                .aspectRatio(1f)
                .shadow(
                    elevation = if (isDark) 18.dp else 12.dp,
                    shape = artShape,
                    ambientColor = Color.Black.copy(alpha = 0.28f),
                    spotColor = Color.Black.copy(alpha = 0.30f),
                )
                .clip(artShape)
                .background(MaterialTheme.colorScheme.surfaceVariant, artShape)
                .border(
                    0.85.dp,
                    MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.14f else 0.10f),
                    artShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            SongArtworkImage(
                song = song,
                modifier = Modifier.fillMaxSize(),
                contentDescription = artworkContentDescription,
            )
        }
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 16.dp, start = 12.dp, end = 12.dp),
        )
        Text(
            text = metaText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
        SongCollectionControls(
            songs = sortedSongs,
            playerController = playerController,
            onOpenNowPlaying = onOpenNowPlaying,
            scope = sortScope,
            currentOption = sortOption,
            onOptionSelected = onSortOptionSelected,
        )
    }
}

@Composable
private fun CollectionSongsGroupCard(
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    subtitleFor: (Song) -> String,
    actions: SongActionConfig,
    preferences: SonoraPreferences,
    playerController: PlayerController,
    onPlay: (Int) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val cardShape = RoundedCornerShape(24.dp)
    val isDark = isDarkUi()
    val dividerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.09f else 0.08f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .sonoraGlassSurface(
                shape = cardShape,
                fallbackBackground = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
    ) {
        CompositionLocalProvider(LocalInsideGlassBackdrop provides true) {
            Column(modifier = Modifier.fillMaxWidth()) {
                songs.forEachIndexed { index, song ->
                    if (index > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 82.dp, end = 16.dp)
                                .height(0.75.dp)
                                .background(dividerColor),
                        )
                    }
                    val isCurrent = currentSongId == song.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isCurrent) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                } else {
                                    Color.Transparent
                                },
                            )
                            .clickable { onPlay(index) }
                            .padding(start = 14.dp, top = 10.dp, end = 8.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = (index + 1).toString().padStart(2, '0'),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.width(24.dp),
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
                                text = song.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCurrent) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = subtitleFor(song),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (isCurrent) {
                            PlayingEqualizer(
                                isPlaying = isPlaying,
                                modifier = Modifier.padding(end = 6.dp),
                            )
                        }
                        SongMoreButton(
                            song = song,
                            preferences = preferences,
                            playerController = playerController,
                            actions = actions,
                            onOpenAlbum = onOpenAlbum,
                            onOpenArtist = onOpenArtist,
                            onChanged = AndroidMusicRepository::notifyMetadataChanged,
                        )
                    }
                }
            }
        }
    }
}

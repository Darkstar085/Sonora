@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.sipun.sonora.feature.nowplaying

import android.app.Activity
import android.widget.Toast
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieAnimatable
import com.airbnb.lottie.compose.rememberLottieComposition
import com.sipun.sonora.R
import com.sipun.sonora.data.media.AudioMetadataEditor
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.domain.Song
import com.sipun.sonora.player.PlayerController
import com.sipun.sonora.player.PlayerState
import com.sipun.sonora.player.RepeatMode
import com.sipun.sonora.ui.components.AddToPlaylistDialog
import com.sipun.sonora.ui.components.SongArtworkImage
import com.sipun.sonora.ui.theme.LocalAccentBrush
import com.sipun.sonora.ui.theme.accentGradientTint
import com.sipun.sonora.ui.theme.classifyWindowLayout
import kotlinx.coroutines.launch

@Composable
fun NowPlayingScreen(
    playerController: PlayerController,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenLyrics: () -> Unit,
) {
    val context = LocalContext.current
    val preferences = remember(context) { SonoraPreferences(context) }
    val state by playerController.state.collectAsStateWithLifecycle()
    val favoriteIds by preferences.favoriteIdsFlow.collectAsStateWithLifecycle()
    val artworkScale = animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.985f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 280f),
        label = "artwork_playback_scale",
    ).value
    val repeatRotation = animateFloatAsState(
        targetValue = when (state.repeatMode) {
            RepeatMode.OFF -> 0f
            RepeatMode.ALL -> 180f
            RepeatMode.ONE -> 360f
        },
        animationSpec = tween(320),
        label = "repeat_rotation",
    ).value
    val shuffleScale = animateFloatAsState(
        targetValue = if (state.shuffleEnabled) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f),
        label = "shuffle_scale",
    ).value
    val playPauseHaloScale: Float
    val playPauseHaloAlpha: Float
    if (state.isPlaying) {
        val playPauseHaloTransition = rememberInfiniteTransition(label = "play_pause_halo")
        playPauseHaloScale = playPauseHaloTransition.animateFloat(
            initialValue = 0.98f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(1_150, easing = FastOutSlowInEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
            ),
            label = "play_pause_halo_scale",
        ).value
        playPauseHaloAlpha = playPauseHaloTransition.animateFloat(
            initialValue = 0.12f,
            targetValue = 0.28f,
            animationSpec = infiniteRepeatable(
                animation = tween(1_150, easing = FastOutSlowInEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
            ),
            label = "play_pause_halo_alpha",
        ).value
    } else {
        playPauseHaloScale = 0.94f
        playPauseHaloAlpha = 0.10f
    }
    val scope = rememberCoroutineScope()
    var showPlaylistPicker by rememberSaveable { mutableStateOf(false) }
    var showMore by rememberSaveable { mutableStateOf(false) }
    var showQueue by rememberSaveable { mutableStateOf(false) }
    var showInfo by rememberSaveable { mutableStateOf(false) }
    var showEditMetadata by rememberSaveable { mutableStateOf(false) }
    var showSpeed by rememberSaveable { mutableStateOf(false) }
    var showSleepTimer by rememberSaveable { mutableStateOf(false) }
    var showRemoveConfirmation by rememberSaveable { mutableStateOf(false) }
    val favorite = state.currentSong?.id?.let { it in favoriteIds } == true
    val favoriteComposition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.fav),
    )
    val favoriteAnimation = rememberLottieAnimatable()
    val placeholderDash = stringResource(R.string.placeholder_dash)
    val defaultAudioFormat = stringResource(R.string.audio_format_default)
    var fileAudioInfo by remember {
        mutableStateOf(AudioInfo(bitrate = placeholderDash, format = defaultAudioFormat, sampleRate = placeholderDash))
    }
    val audioInfo = AudioInfo(
        bitrate = state.audioBitrate.takeIf { it > 0 }?.div(1000)?.let {
            stringResource(R.string.audio_bitrate_kbps, it)
        } ?: fileAudioInfo.bitrate,
        format = fileAudioInfo.format.takeUnless { it == defaultAudioFormat }
            ?: audioFormatLabel(context, state.audioMimeType),
        sampleRate = if (state.audioSampleRate > 0) {
            val khz = state.audioSampleRate / 1000f
            stringResource(
                R.string.audio_sample_rate_khz,
                if (khz % 1f == 0f) khz.toInt().toString() else khz.toString(),
            )
        } else fileAudioInfo.sampleRate,
    )
    val removedFromLibraryText = stringResource(R.string.remove_from_library)
    val removeFromLibraryFailedText = stringResource(R.string.remove_from_library_failed)
    var pendingDeleteSongId by rememberSaveable { mutableStateOf<Long?>(null) }
    val deleteRequestLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            Toast.makeText(
                context,
                removedFromLibraryText,
                Toast.LENGTH_SHORT,
            ).show()
            pendingDeleteSongId?.let(playerController::removeSongById)
        }
        pendingDeleteSongId = null
    }

    LaunchedEffect(state.currentSong?.uri) {
        state.currentSong?.uri?.let { uri ->
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                loadAudioInfo(context, uri)
            }?.let { loadedInfo ->
                fileAudioInfo = loadedInfo
            }
        }
    }

    if (showPlaylistPicker) {
        state.currentSong?.let { song ->
            AddToPlaylistDialog(song.id, preferences) { showPlaylistPicker = false }
        }
    }

    if (showMore) {
        MoreOptionsSheet(
            playbackSpeed = state.playbackSpeed,
            sleepTimerRemainingMs = state.sleepTimerRemainingMs,
            onDismiss = { showMore = false },
            onAlbum = {
                showMore = false
                state.currentSong?.let { onOpenAlbum(it.album) }
            },
            onArtist = {
                showMore = false
                state.currentSong?.let { onOpenArtist(it.artist) }
            },
            onPlaylist = {
                showMore = false
                showPlaylistPicker = true
            },
            onRingtone = {
                showMore = false
                state.currentSong?.let { setAsRingtone(context, it) }
            },
            onSleepTimer = {
                showMore = false
                showSleepTimer = true
            },
            onSpeed = {
                showMore = false
                showSpeed = true
            },
            onEqualizer = {
                showMore = false
                openEqualizer(context)
            },
            onEditMetadata = {
                showMore = false
                showEditMetadata = true
            },
            onInfo = {
                showMore = false
                showInfo = true
            },
            onRemove = {
                showMore = false
                showRemoveConfirmation = true
            },
        )
    }

    if (showQueue) {
        QueueDialog(
            queue = state.queue,
            currentIndex = state.queueIndex,
            onSelect = { index ->
                if (index in state.queue.indices) playerController.playQueue(state.queue, index)
                showQueue = false
            },
            onRemove = { index -> playerController.removeFromQueue(index) },
            onClear = {
                playerController.clearQueue()
                showQueue = false
            },
            onDismiss = { showQueue = false },
        )
    }

    if (showEditMetadata) {
        state.currentSong?.let { song ->
            com.sipun.sonora.ui.components.MetadataEditorDialog(
                song = song,
                onDismiss = { showEditMetadata = false },
                onSaved = { updatedSong ->
                    showEditMetadata = false
                    playerController.updateCurrentSong(updatedSong)
                },
            )
        }
    }

    if (showInfo) {
        state.currentSong?.let { song ->
            SongInfoDialog(song, onDismiss = { showInfo = false })
        }
    }

    if (showSpeed) {
        PlaybackSpeedDialog(
            currentSpeed = state.playbackSpeed,
            onSelect = {
                playerController.setPlaybackSpeed(it)
                showSpeed = false
            },
            onDismiss = { showSpeed = false },
        )
    }

    if (showSleepTimer) {
        SleepTimerDialog(
            remainingMs = state.sleepTimerRemainingMs,
            onSelect = { minutes ->
                playerController.startSleepTimer(minutes)
                showSleepTimer = false
            },
            onDismiss = { showSleepTimer = false },
        )
    }

    if (showRemoveConfirmation) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirmation = false },
            title = { Text(stringResource(R.string.remove_from_library_question)) },
            text = { Text(stringResource(R.string.remove_from_library_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val song = state.currentSong
                        if (song != null) {
                            showRemoveConfirmation = false
                            scope.launch {
                                val uri = song.uri.toUri()
                                val deleteRequest =
                                    AudioMetadataEditor.getDeleteRequestIntentSender(context, uri)
                                if (deleteRequest != null) {
                                    pendingDeleteSongId = song.id
                                    deleteRequestLauncher.launch(
                                        IntentSenderRequest.Builder(deleteRequest).build()
                                    )
                                    return@launch
                                }
                                val removed = AudioMetadataEditor.delete(context, uri)
                                Toast.makeText(
                                    context,
                                    if (removed) {
                                        removedFromLibraryText
                                    } else {
                                        removeFromLibraryFailedText
                                    },
                                    Toast.LENGTH_SHORT,
                                ).show()
                                if (removed) playerController.removeSongById(song.id)
                            }
                        }
                    },
                ) {
                    Text(
                        stringResource(R.string.action_remove),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirmation = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    val toggleFavoriteAction: () -> Unit = {
        state.currentSong?.let { currentSong ->
            val isFavorite = preferences.toggleFavorite(currentSong.id)
            scope.launch {
                favoriteComposition?.let { composition ->
                    if (isFavorite) {
                        favoriteAnimation.animate(
                            composition = composition,
                            iterations = 1,
                        )
                    } else {
                        favoriteAnimation.snapTo(
                            composition = composition,
                            progress = 0f,
                        )
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {},
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            modifier = Modifier
                                .size(24.dp)
                                .accentGradientTint(),
                            tint = Color.White,
                        )
                    }
                },
                actions = {},
            )
        },
    ) { padding ->
        val song = state.currentSong

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            val layout = classifyWindowLayout(maxWidth, maxHeight)
            val useHorizontalTwoPane =
                layout.widthDp >= 600.dp || (layout.isLandscape && layout.widthDp >= 520.dp)

            if (useHorizontalTwoPane) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        val paneScrollState = rememberScrollState()
                        val artSize = minOf(
                            maxWidth * 0.78f,
                            (maxHeight - 108.dp).coerceAtLeast(120.dp),
                            380.dp,
                        ).coerceAtLeast(110.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(paneScrollState),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            NowPlayingArtworkBox(
                                song = song,
                                artworkData = state.artworkData,
                                artSize = artSize,
                                artworkScale = artworkScale,
                            )
                            Spacer(Modifier.height(if (layout.isShortHeight) 12.dp else 18.dp))
                            NowPlayingTitleArtist(song = song)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 480.dp)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center,
                        ) {
                            NowPlayingControlsCard(
                                song = song,
                                state = state,
                                audioInfo = audioInfo,
                                repeatRotation = repeatRotation,
                                shuffleScale = shuffleScale,
                                playPauseHaloScale = playPauseHaloScale,
                                playPauseHaloAlpha = playPauseHaloAlpha,
                                favorite = favorite,
                                favoriteComposition = favoriteComposition,
                                favoriteAnimating = favoriteAnimation.isPlaying,
                                favoriteProgress = favoriteAnimation.progress,
                                playerController = playerController,
                                onOpenLyrics = onOpenLyrics,
                                onShowQueue = { showQueue = true },
                                onToggleFavorite = toggleFavoriteAction,
                                onShowMore = { showMore = true },
                                compactMode = layout.isShortHeight,
                            )
                        }
                    }
                }
            } else if (layout.heightDp < 580.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    NowPlayingTitleArtist(song = song)
                    Spacer(Modifier.height(10.dp))
                    NowPlayingArtworkBox(
                        song = song,
                        artworkData = state.artworkData,
                        artSize = minOf(layout.widthDp * 0.65f, 220.dp),
                        artworkScale = artworkScale,
                    )
                    Spacer(Modifier.height(14.dp))
                    NowPlayingControlsCard(
                        song = song,
                        state = state,
                        audioInfo = audioInfo,
                        repeatRotation = repeatRotation,
                        shuffleScale = shuffleScale,
                        playPauseHaloScale = playPauseHaloScale,
                        playPauseHaloAlpha = playPauseHaloAlpha,
                        favorite = favorite,
                        favoriteComposition = favoriteComposition,
                        favoriteAnimating = favoriteAnimation.isPlaying,
                        favoriteProgress = favoriteAnimation.progress,
                        playerController = playerController,
                        onOpenLyrics = onOpenLyrics,
                        onShowQueue = { showQueue = true },
                        onToggleFavorite = toggleFavoriteAction,
                        onShowMore = { showMore = true },
                        compactMode = true,
                    )
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    NowPlayingTitleArtist(song = song)

                    Spacer(Modifier.height(12.dp))

                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        val artSize = minOf(maxWidth * 0.86f, maxHeight, 368.dp)
                        NowPlayingArtworkBox(
                            song = song,
                            artworkData = state.artworkData,
                            artSize = artSize,
                            artworkScale = artworkScale,
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    NowPlayingControlsCard(
                        song = song,
                        state = state,
                        audioInfo = audioInfo,
                        repeatRotation = repeatRotation,
                        shuffleScale = shuffleScale,
                        playPauseHaloScale = playPauseHaloScale,
                        playPauseHaloAlpha = playPauseHaloAlpha,
                        favorite = favorite,
                        favoriteComposition = favoriteComposition,
                        favoriteAnimating = favoriteAnimation.isPlaying,
                        favoriteProgress = favoriteAnimation.progress,
                        playerController = playerController,
                        onOpenLyrics = onOpenLyrics,
                        onShowQueue = { showQueue = true },
                        onToggleFavorite = toggleFavoriteAction,
                        onShowMore = { showMore = true },
                        modifier = Modifier.widthIn(max = 520.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingTitleArtist(song: Song?) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = song?.title ?: stringResource(R.string.now_playing_empty_title),
                label = "song_title_transition",
            ) { title ->
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            initialDelayMillis = 1_000,
                            repeatDelayMillis = 1_000,
                        ),
                )
            }
        }
        AnimatedContent(
            targetState = song?.artist ?: stringResource(R.string.brand_name),
            label = "song_artist_transition"
        ) { artist ->
            Text(
                artist,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(
                        iterations = Int.MAX_VALUE,
                        initialDelayMillis = 1_000,
                        repeatDelayMillis = 1_000,
                    ),
            )
        }
    }
}

@Composable
private fun NowPlayingArtworkBox(
    song: Song?,
    artworkData: ByteArray?,
    artSize: Dp,
    artworkScale: Float,
) {
    Crossfade(
        targetState = song?.id,
        label = "album_art_transition",
    ) { currentSongId ->
        Box(
            Modifier
                .size(artSize)
                .clip(RoundedCornerShape(30.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (currentSongId != null && song?.id == currentSongId) {
                SongArtworkImage(
                    song = song,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(30.dp))
                        .graphicsLayer {
                            scaleX = artworkScale
                            scaleY = artworkScale
                        },
                    artworkData = artworkData,
                )
            }
        }
    }
}

@Composable
private fun NowPlayingControlsCard(
    song: Song?,
    state: PlayerState,
    audioInfo: AudioInfo,
    repeatRotation: Float,
    shuffleScale: Float,
    playPauseHaloScale: Float,
    playPauseHaloAlpha: Float,
    favorite: Boolean,
    favoriteComposition: LottieComposition?,
    favoriteAnimating: Boolean,
    favoriteProgress: Float,
    playerController: PlayerController,
    onOpenLyrics: () -> Unit,
    onShowQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShowMore: () -> Unit,
    modifier: Modifier = Modifier,
    compactMode: Boolean = false,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        shadowElevation = 2.dp,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 16.dp,
                    vertical = if (compactMode) 10.dp else 14.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!compactMode) {
                Spacer(Modifier.height(4.dp))
            }

            ExpressiveSeekBar(
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                isPlaying = state.isPlaying,
                enabled = song != null && state.durationMs > 0,
                onSeek = playerController::seekTo,
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    formatPlaybackTime(state.positionMs),
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    formatPlaybackTime(state.durationMs),
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Spacer(Modifier.height(if (compactMode) 8.dp else 14.dp))

            AudioInfoPill(
                info = audioInfo,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compactMode) 6.dp else 18.dp),
            )

            Spacer(Modifier.height(if (compactMode) 10.dp else 16.dp))

            val haloOuter = if (compactMode) 80.dp else 96.dp
            val haloAnimated = if (compactMode) 76.dp else 92.dp
            val haloInner = if (compactMode) 70.dp else 84.dp
            val playButtonSize = if (compactMode) 60.dp else 72.dp

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = playerController::cycleRepeat) {
                    val repeatModeLabel = stringResource(
                        when (state.repeatMode) {
                            RepeatMode.OFF -> R.string.playback_repeat_off
                            RepeatMode.ALL -> R.string.playback_repeat_all
                            RepeatMode.ONE -> R.string.playback_repeat_one
                        }
                    )
                    Icon(
                        if (state.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        stringResource(R.string.playback_repeat_mode, repeatModeLabel),
                        modifier = Modifier
                            .graphicsLayer { rotationZ = repeatRotation }
                            .then(
                                if (state.repeatMode != RepeatMode.OFF) Modifier.accentGradientTint()
                                else Modifier
                            ),
                        tint = if (state.repeatMode != RepeatMode.OFF) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = playerController::skipPrevious,
                    enabled = state.hasPrevious || state.positionMs > 3_000L,
                ) {
                    Icon(
                        Icons.Default.SkipPrevious,
                        stringResource(R.string.playback_previous),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Box(
                    modifier = Modifier.size(haloOuter),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(haloAnimated)
                            .graphicsLayer {
                                scaleX = playPauseHaloScale
                                scaleY = playPauseHaloScale
                            }
                            .clip(RoundedCornerShape(50.dp))
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = playPauseHaloAlpha)
                            ),
                    )
                    Box(
                        Modifier
                            .size(haloInner)
                            .clip(RoundedCornerShape(50.dp))
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            ),
                    )
                    FilledIconButton(
                        onClick = playerController::togglePlayPause,
                        enabled = song != null,
                        modifier = Modifier
                            .size(playButtonSize)
                            .clip(RoundedCornerShape(50.dp))
                            .background(LocalAccentBrush.current),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.White,
                        ),
                    ) {
                        AnimatedContent(
                            targetState = state.isPlaying,
                            label = "play_pause_transition"
                        ) { playing ->
                            Icon(
                                if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                stringResource(
                                    if (playing) R.string.playback_pause else R.string.playback_play
                                ),
                                modifier = Modifier.size(if (compactMode) 28.dp else 32.dp),
                                tint = Color.White,
                            )
                        }
                    }
                }
                IconButton(onClick = playerController::skipNext, enabled = state.hasNext) {
                    Icon(
                        Icons.Default.SkipNext,
                        stringResource(R.string.playback_next),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = playerController::toggleShuffle) {
                    Icon(
                        Icons.Default.Shuffle,
                        stringResource(R.string.playback_shuffle),
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = shuffleScale
                                scaleY = shuffleScale
                            }
                            .then(
                                if (state.shuffleEnabled) Modifier.accentGradientTint()
                                else Modifier
                            ),
                        tint = if (state.shuffleEnabled) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Spacer(Modifier.height(if (compactMode) 8.dp else 12.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuickAction(Icons.Default.Description, stringResource(R.string.lyrics_title), onClick = onOpenLyrics)
                QuickAction(Icons.AutoMirrored.Filled.QueueMusic, stringResource(R.string.queue_title), onClick = onShowQueue)
                FavoriteQuickAction(
                    favorite = favorite,
                    composition = favoriteComposition,
                    isPlaying = favoriteAnimating,
                    progress = favoriteProgress,
                    onClick = onToggleFavorite,
                )
                QuickAction(Icons.Default.MoreHoriz, stringResource(R.string.action_more), onClick = onShowMore)
            }
        }
    }
}

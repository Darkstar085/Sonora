@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.sipun.sonora.feature.nowplaying

import android.app.Activity
import android.graphics.RuntimeShader
import android.os.Build
import android.widget.Toast
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieAnimatable
import com.airbnb.lottie.compose.rememberLottieComposition
import com.sipun.sonora.R
import com.sipun.sonora.data.media.AudioMetadataEditor
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.data.preferences.ThemePreferences
import com.sipun.sonora.domain.Song
import com.sipun.sonora.player.PlayerController
import com.sipun.sonora.player.PlayerState
import com.sipun.sonora.player.RepeatMode
import com.sipun.sonora.ui.components.AddToPlaylistDialog
import com.sipun.sonora.ui.components.SongArtworkImage
import com.sipun.sonora.ui.components.SongInfoDialog
import com.sipun.sonora.ui.components.SonoraBackButton
import com.sipun.sonora.ui.theme.LocalAccentBrush
import com.sipun.sonora.ui.theme.LocalGlassBackdrop
import com.sipun.sonora.ui.theme.LocalInsideGlassBackdrop
import com.sipun.sonora.ui.theme.LocalLiquidGlassEnabled
import com.sipun.sonora.ui.theme.SonoraBackdropBox
import com.sipun.sonora.ui.theme.SonoraFloatingGlassMenu
import com.sipun.sonora.ui.theme.SonoraMenuItem
import com.sipun.sonora.ui.theme.SonoraMenuQuickAction
import com.sipun.sonora.ui.theme.accentGradientTint
import com.sipun.sonora.ui.theme.blendBackdropTint
import com.sipun.sonora.ui.theme.classifyWindowLayout
import com.sipun.sonora.ui.theme.extractDominantColor
import com.sipun.sonora.ui.theme.sonoraGlassSurface
import io.github.itshedimisawi.vitro.rememberGlassBackdrop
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
    val themePreferences = remember(context) { ThemePreferences.from(context.applicationContext) }
    val glassEnabled = LocalLiquidGlassEnabled.current
    val animatedAlbumArtPref by themePreferences.animatedAlbumArt.collectAsStateWithLifecycle()
    val fullScreenAlbumArtPref by themePreferences.fullScreenAlbumArt.collectAsStateWithLifecycle()
    val paintEveryCoverPref by themePreferences.paintEveryCover.collectAsStateWithLifecycle()
    val animatedAlbumArt = glassEnabled && animatedAlbumArtPref
    val fullScreenAlbumArt = glassEnabled && fullScreenAlbumArtPref
    val paintEveryCover = glassEnabled && paintEveryCoverPref
    val state by playerController.state.collectAsStateWithLifecycle()
    val favoriteIds by preferences.favoriteIdsFlow.collectAsStateWithLifecycle()
    var driftTimeSec by remember(animatedAlbumArt) { mutableFloatStateOf(0f) }
    LaunchedEffect(animatedAlbumArt, state.isPlaying) {
        if (!animatedAlbumArt || !state.isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    driftTimeSec += ((now - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                }
                lastNanos = now
            }
        }
    }
    val motionScale = if (animatedAlbumArt) heroDriftScale(driftTimeSec) else 1f
    val motionShiftX = if (animatedAlbumArt) heroDriftShiftX(driftTimeSec) else 0f
    val motionShiftY = if (animatedAlbumArt) heroDriftShiftY(driftTimeSec) else 0f
    val artworkScale = motionScale
    var dominantCoverColor by remember(state.currentSong?.id) { mutableStateOf<Color?>(null) }
    LaunchedEffect(state.currentSong?.id, state.artworkData, paintEveryCover) {
        if (!paintEveryCover) {
            dominantCoverColor = null
            return@LaunchedEffect
        }
        val bytes = state.artworkData
        dominantCoverColor = if (bytes != null) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                extractDominantColor(bytes)
            }
        } else {
            val uri = state.currentSong?.uri
            if (uri != null) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val loader = com.sipun.sonora.player.ArtworkLoader(context.applicationContext)
                    extractDominantColor(loader.extractEmbeddedArtwork(uri.toUri()))
                }
            } else {
                null
            }
        }
    }
    val themeBackground = MaterialTheme.colorScheme.background
    val isDark = themeBackground.luminance() < 0.5f
    val targetBackdropColor = if (paintEveryCover && dominantCoverColor != null) {
        blendBackdropTint(dominantCoverColor!!, themeBackground, isDark)
    } else {
        themeBackground
    }
    val animatedBackdropColor by animateColorAsState(
        targetValue = targetBackdropColor,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "now_playing_backdrop_tint",
    )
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
    var moreAnchorBounds by remember { mutableStateOf<Rect?>(null) }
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
    var fileAudioInfo by remember(state.currentSong?.uri) {
        mutableStateOf(AudioInfo(bitrate = placeholderDash, format = defaultAudioFormat, sampleRate = placeholderDash))
    }
    val preferredMimeFormat = audioFormatLabel(context, state.audioMimeType)
    val audioInfo = AudioInfo(
        bitrate = state.audioBitrate.takeIf { it > 0 }?.div(1000)?.let {
            stringResource(R.string.audio_bitrate_kbps, it)
        } ?: fileAudioInfo.bitrate,
        format = when {
            state.audioMimeType.equals("audio/alac", ignoreCase = true) || state.audioBitDepth > 0 -> preferredMimeFormat
            fileAudioInfo.format != defaultAudioFormat -> fileAudioInfo.format
            else -> preferredMimeFormat
        },
        sampleRate = if (state.audioSampleRate > 0) {
            val khz = state.audioSampleRate / 1000f
            stringResource(
                R.string.audio_sample_rate_khz,
                if (khz % 1f == 0f) khz.toInt().toString() else khz.toString(),
            )
        } else fileAudioInfo.sampleRate,
        bitDepthLabel = if (state.audioBitDepth > 0) "${state.audioBitDepth}-bit" else fileAudioInfo.bitDepthLabel,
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

    val nowPlayingBackdrop = rememberGlassBackdrop()
    val nowPlayingOverlayHost = remember { com.sipun.sonora.ui.theme.GlassOverlayHost() }
    androidx.compose.runtime.CompositionLocalProvider(
        LocalGlassBackdrop provides nowPlayingBackdrop,
        LocalInsideGlassBackdrop provides false,
        com.sipun.sonora.ui.theme.LocalGlassOverlayHost provides nowPlayingOverlayHost,
    ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val layout = classifyWindowLayout(maxWidth, maxHeight)
    val useHorizontalTwoPane =
        layout.widthDp >= 600.dp || (layout.isLandscape && layout.widthDp >= 520.dp)
    val showHeroFullscreen =
        fullScreenAlbumArt && !useHorizontalTwoPane && layout.heightDp >= 580.dp
    val heroArtworkVisible = showHeroFullscreen && state.currentSong != null
    val view = LocalView.current
    androidx.compose.runtime.SideEffect {
        if (!heroArtworkVisible) return@SideEffect
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
    }
    DisposableEffect(heroArtworkVisible, view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousLightStatus = controller?.isAppearanceLightStatusBars
        if (heroArtworkVisible && controller != null) {
            controller.isAppearanceLightStatusBars = false
        }
        onDispose {
            if (heroArtworkVisible && controller != null && previousLightStatus != null) {
                controller.isAppearanceLightStatusBars = previousLightStatus
            }
        }
    }
    val containerWidth = maxWidth
    val containerHeight = maxHeight
    val density = LocalDensity.current
    var rootTopPx by remember { mutableFloatStateOf(0f) }
    var controlsTopPx by remember { mutableStateOf<Float?>(null) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootTopPx = it.boundsInRoot().top },
    ) {
    SonoraBackdropBox(backdrop = nowPlayingBackdrop, modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(animatedBackdropColor),
        ) {
            val currentSong = state.currentSong
            var lastMorphedSongId by rememberSaveable { mutableStateOf<Long?>(null) }
            if (heroArtworkVisible && currentSong != null) {
                val shouldMorph = shouldRunHeroMorph(
                    animatedAlbumArt = animatedAlbumArt,
                    currentSongId = currentSong.id,
                    lastMorphedSongId = lastMorphedSongId,
                )
                val morphAnim = remember(currentSong.id, animatedAlbumArt) {
                    Animatable(if (shouldMorph) 0f else 1f)
                }
                LaunchedEffect(currentSong.id, animatedAlbumArt) {
                    if (shouldRunHeroMorph(animatedAlbumArt, currentSong.id, lastMorphedSongId)) {
                        morphAnim.snapTo(0f)
                        morphAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = HERO_MORPH_DURATION_MS,
                                easing = LinearEasing,
                            ),
                        )
                        lastMorphedSongId = currentSong.id
                    } else {
                        morphAnim.snapTo(1f)
                        lastMorphedSongId = currentSong.id
                    }
                }
                val liquidShader = remember {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        runCatching { RuntimeShader(HERO_LIQUID_MORPH_AGSL) }.getOrNull()
                    } else {
                        null
                    }
                }
                val rawMorph = morphAnim.value
                val expand = if (animatedAlbumArt) heroMorphExpandFraction(rawMorph) else 1f
                val waveStrength = if (animatedAlbumArt) heroMorphWaveStrength(rawMorph) else 0f
                val burstProgress = ((rawMorph - HERO_HOLD_FRACTION) / (1f - HERO_HOLD_FRACTION)).coerceIn(0f, 1f)
                val measuredHeroHeightDp = controlsTopPx?.let { topPx ->
                    with(density) { (topPx - rootTopPx).toDp().value }
                }
                val targetFullHeight = heroFrameTargetHeightDp(
                    containerHeightDp = containerHeight.value,
                    measuredControlsTopDp = measuredHeroHeightDp,
                ).dp
                val squareSize = minOf(containerWidth * 0.84f, targetFullHeight * 0.68f)
                val squareLeft = (containerWidth - squareSize) / 2f
                val squareTop = (targetFullHeight - squareSize) * 0.56f
                val frameW = lerp(squareSize, containerWidth, expand)
                val frameH = lerp(squareSize, targetFullHeight, expand)
                val frameX = lerp(squareLeft, 0.dp, expand)
                val frameY = lerp(squareTop, 0.dp, expand)
                val corner = heroMorphCornerDp(expand).dp
                val frameShape = RoundedCornerShape(corner)
                val frameWidthPx = with(density) { frameW.toPx() }
                val frameHeightPx = with(density) { frameH.toPx() }
                val driftFactor = expand
                val heroScale = 1f + (artworkScale - 1f) * driftFactor
                val featherFraction = (0.24f * expand).coerceIn(0f, 0.24f)

                Box(modifier = Modifier.fillMaxSize()) {
                    if (dominantCoverColor != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to dominantCoverColor!!.copy(alpha = if (isDark) 0.56f else 0.72f),
                                        0.62f to dominantCoverColor!!.copy(alpha = if (isDark) 0.42f else 0.56f),
                                        1.0f to dominantCoverColor!!.copy(alpha = if (isDark) 0.36f else 0.46f),
                                    ),
                                ),
                        )
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SongArtworkImage(
                            song = currentSong,
                            artworkData = state.artworkData,
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = 1.18f
                                    scaleY = 1.18f
                                }
                                .blur(56.dp),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.48f to if (isDark) {
                                            Color.Black.copy(alpha = 0.14f)
                                        } else {
                                            animatedBackdropColor.copy(alpha = 0.32f)
                                        },
                                        0.66f to if (isDark) {
                                            Color.Black.copy(alpha = 0.30f)
                                        } else {
                                            animatedBackdropColor.copy(alpha = 0.52f)
                                        },
                                        1.0f to if (isDark) {
                                            animatedBackdropColor.copy(alpha = 0.56f)
                                        } else {
                                            animatedBackdropColor.copy(alpha = 0.74f)
                                        },
                                    ),
                                ),
                        )
                    }
                    AnimatedContent(
                        targetState = currentSong,
                        contentKey = { it.id },
                        contentAlignment = Alignment.TopStart,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(240)))
                                .using(SizeTransform(clip = false))
                        },
                        label = "hero_artwork_song_change",
                    ) { targetSong ->
                        val isActiveSong = targetSong.id == currentSong.id
                        val renderModifier = if (isActiveSong && (waveStrength > 0.002f || featherFraction > 0.002f)) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && liquidShader != null) {
                                Modifier.graphicsLayer {
                                    renderEffect = buildLiquidMorphRenderEffect(
                                        shader = liquidShader,
                                        widthPx = frameWidthPx,
                                        heightPx = frameHeightPx,
                                        expandProgress = burstProgress,
                                        strength = waveStrength,
                                        featherFraction = featherFraction,
                                    )
                                }
                            } else if (waveStrength > 0.002f) {
                                Modifier.blur((waveStrength * 10f).dp)
                            } else {
                                Modifier
                            }
                        } else {
                            Modifier
                        }
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .offset(x = frameX, y = frameY)
                                    .size(width = frameW, height = frameH)
                                    .shadow(
                                        elevation = (14f * (1f - expand)).dp,
                                        shape = frameShape,
                                        clip = false,
                                    )
                                    .clip(frameShape)
                                    .then(renderModifier),
                            ) {
                                SongArtworkImage(
                                    song = targetSong,
                                    artworkData = if (isActiveSong) state.artworkData else null,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = heroScale
                                            scaleY = heroScale
                                            translationX = motionShiftX * driftFactor
                                            translationY = motionShiftY * driftFactor
                                        },
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = if (isDark) 0.24f else 0.16f),
                                    0.14f to Color.Transparent,
                                    1.0f to Color.Transparent,
                                ),
                            ),
                    )
                }
            } else if (paintEveryCover && dominantCoverColor != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    dominantCoverColor!!.copy(alpha = if (isDark) 0.28f else 0.18f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
            }
        }
    }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {},
                navigationIcon = {
                    SonoraBackButton(
                        onClick = onBack,
                        iconTint = if (heroArtworkVisible) Color.White else null,
                        overArtwork = heroArtworkVisible,
                    )
                },
                actions = {},
            )
        },
    ) { padding ->
        val song = state.currentSong

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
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
                                motionShiftX = motionShiftX,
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
                                onMoreBoundsChanged = { moreAnchorBounds = it },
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
                        motionShiftX = motionShiftX,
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
                        onMoreBoundsChanged = { moreAnchorBounds = it },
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
                    if (showHeroFullscreen) {
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxWidth()
                                .padding(start = 6.dp, end = 6.dp, bottom = 10.dp)
                                .onGloballyPositioned { coords ->
                                    controlsTopPx = coords.boundsInRoot().top
                                },
                        ) {
                            NowPlayingTitleArtist(
                                song = song,
                                overArtwork = heroArtworkVisible,
                                alignStart = true,
                            )
                        }
                    } else {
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
                                motionShiftX = motionShiftX,
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                    }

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
                        onMoreBoundsChanged = { moreAnchorBounds = it },
                        frameless = showHeroFullscreen && !glassEnabled,
                        glassOverHero = showHeroFullscreen && glassEnabled,
                        modifier = Modifier.widthIn(max = 520.dp),
                    )
                }
            }
        }
    }
    if (showMore) {
        val song = state.currentSong
        val sleepRemaining = state.sleepTimerRemainingMs
        val sleepLabel = if (sleepRemaining != null) {
            stringResource(R.string.sleep_timer_active, formatPlaybackTime(sleepRemaining))
        } else {
            stringResource(R.string.sleep_timer_title)
        }
        val speedText = if (state.playbackSpeed != 1f) {
            stringResource(R.string.playback_speed_active, speedLabel(state.playbackSpeed))
        } else {
            stringResource(R.string.playback_speed_title)
        }
        val quickActions = listOf(
            SonoraMenuQuickAction(
                icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                label = stringResource(R.string.action_quick_playlist),
                onClick = { showPlaylistPicker = true },
            ),
            SonoraMenuQuickAction(
                icon = if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                label = stringResource(R.string.action_quick_favorite),
                active = favorite,
                favoriteLottie = true,
                onClick = toggleFavoriteAction,
            ),
            SonoraMenuQuickAction(
                icon = Icons.Default.Info,
                label = stringResource(R.string.action_quick_info),
                onClick = { showInfo = true },
            ),
        )
        val items = listOf(
            SonoraMenuItem(
                icon = Icons.Default.Album,
                label = stringResource(R.string.action_go_to_album),
                subtitle = song?.album,
                onClick = { song?.let { onOpenAlbum(it.album) } },
            ),
            SonoraMenuItem(
                icon = Icons.Default.Person,
                label = stringResource(R.string.action_go_to_artist),
                subtitle = song?.artist,
                onClick = { song?.let { onOpenArtist(it.artist) } },
            ),
            SonoraMenuItem(
                icon = Icons.Default.Notifications,
                label = stringResource(R.string.action_set_as_ringtone),
                dividerAbove = true,
                onClick = { song?.let { setAsRingtone(context, it) } },
            ),
            SonoraMenuItem(
                icon = Icons.Default.Timer,
                label = sleepLabel,
                onClick = { showSleepTimer = true },
            ),
            SonoraMenuItem(
                icon = Icons.Default.Speed,
                label = speedText,
                onClick = { showSpeed = true },
            ),
            SonoraMenuItem(
                icon = Icons.Default.Equalizer,
                label = stringResource(R.string.equalizer_title),
                onClick = { openEqualizer(context) },
            ),
            SonoraMenuItem(
                icon = Icons.Default.Edit,
                label = stringResource(R.string.edit_metadata),
                dividerAbove = true,
                onClick = { showEditMetadata = true },
            ),
            SonoraMenuItem(
                icon = Icons.Default.DeleteOutline,
                label = stringResource(R.string.remove_from_library),
                destructive = true,
                dividerAbove = true,
                onClick = { showRemoveConfirmation = true },
            ),
        )
        SonoraFloatingGlassMenu(
            quickActions = quickActions,
            items = items,
            onDismiss = { showMore = false },
            anchorRect = moreAnchorBounds,
        )
    }
    if (showPlaylistPicker) {
        state.currentSong?.let { song ->
            AddToPlaylistDialog(song.id, preferences) { showPlaylistPicker = false }
        }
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
            SongInfoDialog(
                song = song,
                onDismiss = { showInfo = false },
                fallbackDurationMs = state.durationMs,
                fallbackBitDepth = state.audioBitDepth,
            )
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
        com.sipun.sonora.ui.theme.SonoraHostedGlassDialog(
            onDismiss = { showRemoveConfirmation = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.remove_from_library_question),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    stringResource(R.string.remove_from_library_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    com.sipun.sonora.ui.theme.ConcentricPillButton(
                        onClick = { showRemoveConfirmation = false },
                        variant = com.sipun.sonora.ui.theme.PillVariant.Neutral,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    com.sipun.sonora.ui.theme.ConcentricPillButton(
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
                        variant = com.sipun.sonora.ui.theme.PillVariant.Primary,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.action_remove))
                    }
                }
            }
        }
    }

    nowPlayingOverlayHost.content?.invoke()
    }
    }
    }
}

@Composable
private fun NowPlayingTitleArtist(
    song: Song?,
    overArtwork: Boolean = false,
    alignStart: Boolean = false,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val titleColor = when {
        overArtwork && isDark -> Color.White
        else -> MaterialTheme.colorScheme.onBackground
    }
    val artistColor = when {
        overArtwork && isDark -> Color.White.copy(alpha = 0.80f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val alignment = if (alignStart) Alignment.Start else Alignment.CenterHorizontally
    val textAlign = if (alignStart) TextAlign.Start else TextAlign.Center
    val boxAlign = if (alignStart) Alignment.CenterStart else Alignment.Center
    val textShadow = if (overArtwork && isDark) {
        androidx.compose.ui.graphics.Shadow(
            color = Color.Black.copy(alpha = 0.35f),
            blurRadius = 6f,
        )
    } else {
        null
    }
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = alignment,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            contentAlignment = boxAlign,
        ) {
            AnimatedContent(
                targetState = song?.title ?: stringResource(R.string.now_playing_empty_title),
                label = "song_title_transition",
            ) { title ->
                Text(
                    title,
                    color = titleColor,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        shadow = textShadow,
                    ),
                    textAlign = textAlign,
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
                color = artistColor,
                style = MaterialTheme.typography.bodyLarge.copy(shadow = textShadow),
                textAlign = textAlign,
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
    motionShiftX: Float = 0f,
) {
    AnimatedContent(
        targetState = song?.id,
        transitionSpec = {
            (scaleIn(
                initialScale = 0.88f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
            ) + slideInHorizontally(animationSpec = tween(280)) { it / 8 } + fadeIn(tween(260))) togetherWith
                (scaleOut(targetScale = 0.88f) + slideOutHorizontally(animationSpec = tween(240)) { -it / 8 } + fadeOut(tween(200)))
        },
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
                            translationX = motionShiftX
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
    onMoreBoundsChanged: (Rect) -> Unit = {},
    frameless: Boolean = false,
    glassOverHero: Boolean = false,
    compactMode: Boolean = false,
) {
    val cardShape = RoundedCornerShape(28.dp)
    val overlayTint = com.sipun.sonora.ui.theme.rememberGlassOverlayTint()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = if (frameless) 6.dp else 12.dp)
            .then(
                if (frameless) {
                    Modifier
                } else {
                    Modifier.sonoraGlassSurface(
                        shape = cardShape,
                        tint = if (glassOverHero) overlayTint else Color.Unspecified,
                        fallbackBackground = MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                },
            ),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            LocalInsideGlassBackdrop provides !frameless,
        ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (frameless) 2.dp else 16.dp,
                    vertical = if (compactMode) 10.dp else if (frameless) 8.dp else 14.dp,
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
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    formatPlaybackTime(state.durationMs),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Spacer(Modifier.height(if (compactMode) 8.dp else 14.dp))

            AudioInfoPill(
                info = audioInfo,
                overGlass = glassOverHero,
                modifier = Modifier.padding(horizontal = if (compactMode) 0.dp else 2.dp),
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
                QuickAction(
                    Icons.Default.MoreHoriz,
                    stringResource(R.string.action_more),
                    modifier = Modifier.onGloballyPositioned { onMoreBoundsChanged(it.boundsInRoot()) },
                    onClick = onShowMore,
                )
            }
        }
        }
    }
}

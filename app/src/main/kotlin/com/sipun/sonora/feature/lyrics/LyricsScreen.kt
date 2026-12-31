package com.sipun.sonora.feature.lyrics

import android.app.Activity
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SaveAlt
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sipun.sonora.R
import com.sipun.sonora.data.lyrics.Lyrics
import com.sipun.sonora.data.lyrics.LyricsRepository
import com.sipun.sonora.data.lyrics.LyricsWordSpan
import com.sipun.sonora.data.lyrics.WordSweep
import com.sipun.sonora.data.lyrics.resolveWordSpans
import com.sipun.sonora.data.lyrics.wordSweepAt
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.domain.Song
import com.sipun.sonora.player.ArtworkLoader
import com.sipun.sonora.player.PlayerController
import com.sipun.sonora.ui.components.SongArtworkImage
import com.sipun.sonora.ui.components.SonoraBackButton
import com.sipun.sonora.ui.theme.InterFont
import com.sipun.sonora.ui.theme.LocalAccentBrush
import com.sipun.sonora.ui.theme.LocalGlassBackdrop
import com.sipun.sonora.ui.theme.LocalInsideGlassBackdrop
import com.sipun.sonora.ui.theme.LocalLiquidGlassEnabled
import com.sipun.sonora.ui.theme.SonoraBackdropBox
import com.sipun.sonora.ui.theme.classifyWindowLayout
import com.sipun.sonora.ui.theme.extractDominantColor
import com.sipun.sonora.ui.theme.rememberAlphaHairlineColor
import com.sipun.sonora.ui.theme.sonoraGlassSurface
import com.sipun.sonora.ui.theme.sonoraPressScale
import io.github.itshedimisawi.vitro.rememberGlassBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsScreen(playerController: PlayerController, onBack: () -> Unit) {
    val state by playerController.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val repository = remember(context) { LyricsRepository(context.applicationContext) }
    val preferences = remember(context) { SonoraPreferences(context.applicationContext) }
    val favoriteIds by preferences.favoriteIdsFlow.collectAsStateWithLifecycle()
    val glassEnabled = LocalLiquidGlassEnabled.current
    var lyrics by remember { mutableStateOf<Lyrics?>(null) }
    var loading by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var lyricsEmbedded by remember(state.currentSong?.id) { mutableStateOf(false) }
    var pendingEmbedTrigger by remember { mutableIntStateOf(0) }
    val embedSuccessMsg = stringResource(R.string.lyrics_embed_success)
    val embedFailedMsg = stringResource(R.string.lyrics_embed_failed)
    val embedScope = androidx.compose.runtime.rememberCoroutineScope()
    val writeAccessLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            pendingEmbedTrigger += 1
        }
    }

    fun triggerEmbedLyrics(targetSong: Song, targetLyrics: Lyrics, silent: Boolean = false) {
        embedScope.launch {
            val text = com.sipun.sonora.data.media.AudioMetadataEditor.formatLyricsAsLrc(targetLyrics)
            if (text.isBlank()) return@launch
            runCatching {
                com.sipun.sonora.data.media.AudioMetadataEditor.embedLyrics(context, targetSong, text)
            }.onSuccess {
                lyricsEmbedded = true
                if (!silent) {
                    android.widget.Toast.makeText(context, embedSuccessMsg, android.widget.Toast.LENGTH_SHORT).show()
                }
            }.onFailure { err ->
                if (!silent && err is com.sipun.sonora.data.media.MediaWriteAccessRequiredException) {
                    val sender = com.sipun.sonora.data.media.AudioMetadataEditor.getWriteRequestIntentSender(
                        context,
                        targetSong.uri.toUri(),
                    )
                    if (sender != null) {
                        writeAccessLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(sender).build())
                    }
                } else if (!silent) {
                    android.widget.Toast.makeText(context, embedFailedMsg, android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(pendingEmbedTrigger) {
        if (pendingEmbedTrigger == 0) return@LaunchedEffect
        val targetSong = state.currentSong ?: return@LaunchedEffect
        val targetLyrics = lyrics ?: return@LaunchedEffect
        triggerEmbedLyrics(targetSong, targetLyrics)
    }

    LaunchedEffect(state.currentSong?.id, retry) {
        val song = state.currentSong ?: return@LaunchedEffect
        loading = true
        lyrics = null
        lyricsEmbedded = false
        try {
            val fetched = repository.get(song, forceRefresh = retry > 0)
            lyrics = fetched
            if (fetched != null && fetched.lines.isNotEmpty() && preferences.autoEmbedLyrics()) {
                val sender = com.sipun.sonora.data.media.AudioMetadataEditor.getWriteRequestIntentSender(
                    context,
                    song.uri.toUri(),
                )
                if (sender == null) {
                    triggerEmbedLyrics(song, fetched, silent = true)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            lyrics = null
        } finally {
            loading = false
        }
    }

    val song = state.currentSong
    if (glassEnabled && song != null) {
        GlassLyricsScreen(
            song = song,
            artworkData = state.artworkData,
            lyrics = lyrics,
            loading = loading,
            positionMs = state.positionMs,
            isPlaying = state.isPlaying,
            playbackSpeed = state.playbackSpeed,
            favorite = song.id in favoriteIds,
            lyricsEmbedded = lyricsEmbedded,
            onEmbedLyrics = lyrics?.takeIf { it.lines.isNotEmpty() }?.let { activeLyrics ->
                { triggerEmbedLyrics(song, activeLyrics) }
            },
            onToggleFavorite = { preferences.toggleFavorite(song.id) },
            onRetry = { retry++ },
            onSeek = playerController::seekTo,
            onBack = onBack,
        )
        return
    }

    ClassicLyricsScreen(
        song = song,
        artworkData = state.artworkData,
        lyrics = lyrics,
        loading = loading,
        positionMs = state.positionMs,
        isPlaying = state.isPlaying,
        playbackSpeed = state.playbackSpeed,
        onRetry = { retry++ },
        onSeek = playerController::seekTo,
        onBack = onBack,
    )
}

@Composable
private fun GlassLyricsScreen(
    song: Song,
    artworkData: ByteArray?,
    lyrics: Lyrics?,
    loading: Boolean,
    positionMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
    favorite: Boolean,
    lyricsEmbedded: Boolean = false,
    onEmbedLyrics: (() -> Unit)? = null,
    onToggleFavorite: () -> Unit,
    onRetry: () -> Unit,
    onSeek: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lyricsBackdrop = rememberGlassBackdrop()
    var dominantColor by remember(song.id) { mutableStateOf<Color?>(null) }

    LaunchedEffect(song.id, artworkData) {
        dominantColor = withContext(Dispatchers.IO) {
            val bytes = artworkData ?: ArtworkLoader(context.applicationContext)
                .extractEmbeddedArtwork(song.uri.toUri())
            extractDominantColor(bytes)
        }
    }

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
    }
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousLightStatus = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (controller != null && previousLightStatus != null) {
                controller.isAppearanceLightStatusBars = previousLightStatus
            }
        }
    }

    val scrimBase = remember(dominantColor) {
        val base = dominantColor ?: Color(0xFF28262A)
        Color(
            red = (base.red * 0.36f).coerceIn(0.06f, 0.28f),
            green = (base.green * 0.36f).coerceIn(0.06f, 0.28f),
            blue = (base.blue * 0.36f).coerceIn(0.06f, 0.28f),
            alpha = 1f,
        )
    }
    val animatedScrim by animateColorAsState(
        targetValue = scrimBase,
        animationSpec = tween(600),
        label = "lyrics_scrim_color",
    )

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedDragY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
        label = "lyrics_sheet_drag",
    )
    val dismissThresholdPx = with(LocalDensity.current) { 96.dp.toPx() }
    val density = LocalDensity.current
    val canBlurBackdrop = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val peelProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        peelProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(420, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        )
    }
    val peel = peelProgress.value
    val bodyPeel = ((peel - 0.12f) / 0.88f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(animatedScrim)
            .offset { IntOffset(0, animatedDragY.roundToInt().coerceAtLeast(0)) },
    ) {
        SonoraBackdropBox(backdrop = lyricsBackdrop, modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
                SongArtworkImage(
                    song = song,
                    artworkData = artworkData,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.30f
                            scaleY = 1.30f
                        }
                        .then(if (canBlurBackdrop) Modifier.blur(58.dp) else Modifier),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to animatedScrim.copy(alpha = if (canBlurBackdrop) 0.58f else 0.82f),
                                0.45f to animatedScrim.copy(alpha = if (canBlurBackdrop) 0.52f else 0.78f),
                                1.0f to animatedScrim.copy(alpha = if (canBlurBackdrop) 0.72f else 0.92f),
                            ),
                        ),
                )
            }
        }

        CompositionLocalProvider(
            LocalGlassBackdrop provides lyricsBackdrop,
            LocalInsideGlassBackdrop provides false,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                val layout = classifyWindowLayout(maxWidth, maxHeight)
                Column(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(onBack) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (dragOffsetY >= dismissThresholdPx) {
                                            onBack()
                                        }
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = { dragOffsetY = 0f },
                                    onVerticalDrag = { _, dragAmount ->
                                        dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                                    },
                                )
                            }
                            .padding(top = 10.dp, bottom = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.44f)),
                        )
                        Spacer(Modifier.height(14.dp))
                        GlassLyricsHeaderRow(
                            song = song,
                            artworkData = artworkData,
                            favorite = favorite,
                            lyricsEmbedded = lyricsEmbedded,
                            onEmbedLyrics = onEmbedLyrics,
                            onToggleFavorite = onToggleFavorite,
                            onClose = onBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .graphicsLayer {
                                    alpha = peel
                                    val s = 0.88f + 0.12f * peel
                                    scaleX = s
                                    scaleY = s
                                    translationY = with(density) { (18.dp * (1f - peel)).toPx() }
                                },
                        )
                    }

                    if (layout.useTwoPane) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(0.36f)
                                    .widthIn(max = 300.dp)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Box(
                                    Modifier
                                        .widthIn(max = 220.dp)
                                        .fillMaxWidth(0.84f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp)),
                                ) {
                                    SongArtworkImage(
                                        song = song,
                                        artworkData = artworkData,
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = song.title,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = song.artist,
                                    color = Color.White.copy(alpha = 0.76f),
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            GlassLyricsBody(
                                loading = loading,
                                lyrics = lyrics,
                                positionMs = positionMs,
                                isPlaying = isPlaying,
                                playbackSpeed = playbackSpeed,
                                onRetry = onRetry,
                                onSeek = onSeek,
                                modifier = Modifier
                                    .weight(0.64f)
                                    .fillMaxHeight(),
                            )
                        }
                    } else {
                        GlassLyricsBody(
                            loading = loading,
                            lyrics = lyrics,
                            positionMs = positionMs,
                            isPlaying = isPlaying,
                            playbackSpeed = playbackSpeed,
                            onRetry = onRetry,
                            onSeek = onSeek,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .graphicsLayer {
                                    alpha = bodyPeel
                                    translationY = with(density) { (26.dp * (1f - bodyPeel)).toPx() }
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun GlassLyricsHeaderRow(
    song: Song,
    artworkData: ByteArray?,
    favorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    lyricsEmbedded: Boolean = false,
    onEmbedLyrics: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp)),
        ) {
            SongArtworkImage(
                song = song,
                artworkData = artworkData,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 14.dp),
        ) {
            Text(
                text = song.title,
                color = Color.White,
                fontFamily = InterFont,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = song.artist,
                color = Color.White.copy(alpha = 0.76f),
                fontFamily = InterFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onEmbedLyrics != null) {
                GlassCircleIconButton(onClick = onEmbedLyrics) {
                    Icon(
                        imageVector = if (lyricsEmbedded) Icons.Rounded.Check else Icons.Rounded.SaveAlt,
                        contentDescription = stringResource(
                            if (lyricsEmbedded) R.string.lyrics_embedded else R.string.lyrics_embed,
                        ),
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            var favBurstKey by remember(song.id) { mutableIntStateOf(0) }
            GlassCircleIconButton(
                onClick = {
                    if (!favorite) favBurstKey += 1
                    onToggleFavorite()
                },
            ) {
                com.sipun.sonora.ui.components.FavoriteLottieIcon(
                    favorite = favorite,
                    burstKey = favBurstKey,
                    contentDescription = stringResource(R.string.action_quick_favorite),
                    tint = Color.White,
                    iconSize = 19.dp,
                    lottieSize = 36.dp,
                )
            }
            GlassCircleIconButton(
                onClick = onClose,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun GlassCircleIconButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(38.dp)
            .sonoraPressScale(interactionSource, 0.90f)
            .sonoraGlassSurface(
                shape = CircleShape,
                clear = true,
                tint = Color.White.copy(alpha = 0.14f),
                interactive = true,
                interactionSource = interactionSource,
                borderBrush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.10f)),
                ),
                fallbackBackground = Color.White.copy(alpha = 0.16f),
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun GlassLyricsBody(
    loading: Boolean,
    lyrics: Lyrics?,
    positionMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
    onRetry: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        loading -> Box(modifier = modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White.copy(alpha = 0.90f))
        }

        lyrics == null || lyrics.lines.isEmpty() -> Column(
            modifier = modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.lyrics_unavailable),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            val retryInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .sonoraPressScale(retryInteraction, 0.94f)
                    .sonoraGlassSurface(
                        shape = CircleShape,
                        clear = true,
                        tint = Color.White.copy(alpha = 0.18f),
                        interactive = true,
                        interactionSource = retryInteraction,
                        fallbackBackground = Color.White.copy(alpha = 0.20f),
                    )
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = retryInteraction,
                        indication = null,
                        onClick = onRetry,
                    )
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.lyrics_retry),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        else -> ImmersiveLyricsList(
            lyrics = lyrics,
            positionMs = positionMs,
            isPlaying = isPlaying,
            playbackSpeed = playbackSpeed,
            onSeek = onSeek,
            modifier = modifier,
        )
    }
}

@Composable
internal fun ImmersiveLyricsList(
    lyrics: Lyrics,
    positionMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    playbackSpeed: Float = 1f,
) {
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val smoothPosMs = rememberSmoothPositionMs(lyrics, positionMs, isPlaying, playbackSpeed)
    val wordSpansByLine = remember(lyrics) {
        lyrics.lines.mapIndexed { idx, line ->
            line.resolveWordSpans(lyrics.lines.getOrNull(idx + 1)?.startMs)
        }
    }
    val currentPos by rememberUpdatedState(smoothPosMs)
    val active by remember(lyrics) {
        derivedStateOf {
            if (!lyrics.synced) -1
            else lyrics.lines.indexOfLast {
                (it.startMs ?: Long.MAX_VALUE) <= currentPos
            }
        }
    }
    val userBrowsing = rememberUserBrowsingState(listState)
    AutoScrollToActiveLine(
        listState = listState,
        active = active,
        userBrowsing = userBrowsing,
        anchorFraction = 0.22f,
    )

    val topFadeAlpha by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / with(density) { 40.dp.toPx() }).coerceIn(0f, 1f)
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val bottomPadding = (maxHeight * 0.56f).coerceAtLeast(180.dp)
        val topFadePx = with(density) { 44.dp.toPx() }
        val bottomFadePx = with(density) { 104.dp.toPx() }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .edgeFadeMask(topFadePx, bottomFadePx, topFadeAlpha),
            contentPadding = PaddingValues(
                start = 24.dp,
                end = 24.dp,
                top = 28.dp,
                bottom = bottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            itemsIndexed(lyrics.lines) { index, line ->
                val isActive = index == active
                val distance = if (active >= 0) abs(index - active) else 0
                val targetAlpha = when {
                    !lyrics.synced -> 0.90f
                    isActive -> 1f
                    userBrowsing -> 0.72f
                    distance == 1 -> 0.42f
                    distance == 2 -> 0.30f
                    distance == 3 -> 0.22f
                    else -> 0.16f
                }
                val lineColor by animateColorAsState(
                    targetValue = Color.White.copy(alpha = targetAlpha),
                    animationSpec = tween(260),
                    label = "glass_lyrics_color",
                )
                val targetBlur: Dp = if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    lyrics.synced &&
                    !isActive &&
                    !userBrowsing
                ) {
                    (distance.coerceAtMost(4) * 1.45f).dp
                } else {
                    0.dp
                }
                val lineBlur by animateDpAsState(
                    targetValue = targetBlur,
                    animationSpec = tween(300),
                    label = "glass_lyrics_blur",
                )
                val lineScale by animateFloatAsState(
                    targetValue = if (isActive) 1.02f else 0.985f,
                    animationSpec = spring(dampingRatio = 0.76f, stiffness = 280f),
                    label = "glass_lyrics_scale",
                )

                val sweep = if (isActive && lyrics.synced) {
                    wordSweepAt(wordSpansByLine[index], smoothPosMs)
                } else {
                    null
                }
                val textStyle = TextStyle(
                    fontFamily = InterFont,
                    fontSize = 27.sp,
                    lineHeight = 35.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                )

                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = line.startMs != null) {
                            line.startMs?.let(onSeek)
                        }
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            scaleX = lineScale
                            scaleY = lineScale
                        }
                        .then(if (lineBlur > 0.dp) Modifier.blur(lineBlur) else Modifier)
                        .padding(vertical = 2.dp),
                ) {
                    if (isActive && lyrics.synced) {
                        LyricsWordByWordText(
                            text = line.text,
                            style = textStyle,
                            dimColor = Color.White.copy(alpha = 0.36f),
                            activeColor = Color.White,
                            sweep = sweep,
                        )
                    } else {
                        Text(
                            text = line.text,
                            style = textStyle,
                            color = lineColor,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClassicLyricsScreen(
    song: Song?,
    artworkData: ByteArray?,
    lyrics: Lyrics?,
    loading: Boolean,
    positionMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
    onRetry: () -> Unit,
    onSeek: (Long) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.lyrics_title),
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    SonoraBackButton(onClick = onBack)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        if (song == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.lyrics_unavailable),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }

        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            val layout = classifyWindowLayout(maxWidth, maxHeight)

            if (layout.useTwoPane) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.36f)
                            .widthIn(max = 320.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            Modifier
                                .widthIn(max = if (layout.isShortHeight) 168.dp else 230.dp)
                                .fillMaxWidth(0.84f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            SongArtworkImage(
                                song = song,
                                artworkData = artworkData,
                                modifier = Modifier.fillMaxSize(),
                                contentDescription = null,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            song.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            song.artist,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    LyricsCardArea(
                        loading = loading,
                        currentLyrics = lyrics,
                        positionMs = positionMs,
                        isPlaying = isPlaying,
                        playbackSpeed = playbackSpeed,
                        onRetry = onRetry,
                        onSeek = onSeek,
                        modifier = Modifier
                            .weight(0.64f)
                            .fillMaxHeight()
                            .padding(bottom = 12.dp),
                    )
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                ) {
                    val thumbSize = if (layout.isShortHeight) 80.dp else 120.dp
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(thumbSize)
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            SongArtworkImage(
                                song = song,
                                artworkData = artworkData,
                                modifier = Modifier.fillMaxSize(),
                                contentDescription = null,
                            )
                        }

                        Column(
                            Modifier
                                .weight(1f)
                                .padding(start = 20.dp),
                        ) {
                            Text(
                                song.title,
                                style = if (layout.isShortHeight) {
                                    MaterialTheme.typography.titleLarge
                                } else {
                                    MaterialTheme.typography.headlineMedium
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                song.artist,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    LyricsCardArea(
                        loading = loading,
                        currentLyrics = lyrics,
                        positionMs = positionMs,
                        isPlaying = isPlaying,
                        playbackSpeed = playbackSpeed,
                        onRetry = onRetry,
                        onSeek = onSeek,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricsCardArea(
    loading: Boolean,
    currentLyrics: Lyrics?,
    positionMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
    onRetry: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        loading -> Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }

        currentLyrics == null || currentLyrics.lines.isEmpty() -> Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.lyrics_unavailable),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(LocalAccentBrush.current),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                ),
            ) {
                Text(stringResource(R.string.lyrics_retry))
            }
        }

        else -> LyricsCard(
            lyrics = currentLyrics,
            positionMs = positionMs,
            isPlaying = isPlaying,
            playbackSpeed = playbackSpeed,
            onSeek = onSeek,
            modifier = modifier,
        )
    }
}

@Composable
internal fun LyricsCard(
    lyrics: Lyrics,
    positionMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    playbackSpeed: Float = 1f,
) {
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val smoothPosMs = rememberSmoothPositionMs(lyrics, positionMs, isPlaying, playbackSpeed)
    val wordSpansByLine = remember(lyrics) {
        lyrics.lines.mapIndexed { idx, line ->
            line.resolveWordSpans(lyrics.lines.getOrNull(idx + 1)?.startMs)
        }
    }
    val currentPos by rememberUpdatedState(smoothPosMs)
    val active by remember(lyrics) {
        derivedStateOf {
            if (!lyrics.synced) -1
            else lyrics.lines.indexOfLast {
                (it.startMs ?: Long.MAX_VALUE) <= currentPos
            }
        }
    }
    val userBrowsing = rememberUserBrowsingState(listState)
    AutoScrollToActiveLine(
        listState = listState,
        active = active,
        userBrowsing = userBrowsing,
        anchorFraction = 0.5f,
    )

    val topFadeAlpha by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / with(density) { 48.dp.toPx() }).coerceIn(0f, 1f)
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(0.85.dp, rememberAlphaHairlineColor(), RoundedCornerShape(30.dp)),
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val bottomPadding = (maxHeight * 0.45f).coerceAtLeast(160.dp)
            val topFadePx = with(density) { 72.dp.toPx() }
            val bottomFadePx = with(density) { 84.dp.toPx() }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .edgeFadeMask(topFadePx, bottomFadePx, topFadeAlpha),
                contentPadding = PaddingValues(
                    start = 28.dp,
                    end = 24.dp,
                    top = 36.dp,
                    bottom = bottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed(lyrics.lines) { index, line ->
                    val isActive = index == active
                    val distance = if (active >= 0) abs(index - active) else 0
                    val textColor by animateColorAsState(
                        targetValue = if (isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(
                                alpha = when {
                                    !lyrics.synced -> 0.88f
                                    userBrowsing -> 0.72f
                                    distance == 1 -> 0.56f
                                    distance == 2 -> 0.36f
                                    else -> 0.22f
                                },
                            )
                        },
                        animationSpec = tween(durationMillis = 240),
                        label = "lyrics_text_color",
                    )
                    val markerProgress = animateFloatAsState(
                        targetValue = if (isActive) 1f else 0f,
                        animationSpec = tween(durationMillis = 260),
                        label = "lyrics_marker_progress",
                    ).value
                    val lineScale by animateFloatAsState(
                        targetValue = if (isActive) 1.03f else 0.985f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 300f),
                        label = "lyrics_line_scale",
                    )
                    val targetBlur = if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        lyrics.synced &&
                        !isActive &&
                        !userBrowsing &&
                        distance >= 2
                    ) {
                        (distance.coerceAtMost(4) * 0.75f).dp
                    } else {
                        0.dp
                    }
                    val lineBlur by animateDpAsState(
                        targetValue = targetBlur,
                        animationSpec = tween(durationMillis = 260),
                        label = "lyrics_line_blur",
                    )
                    val sweep = if (isActive && lyrics.synced) {
                        wordSweepAt(wordSpansByLine[index], smoothPosMs)
                    } else {
                        null
                    }
                    val textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = InterFont,
                        fontSize = 22.sp,
                        lineHeight = 32.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                    )

                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = line.startMs != null) {
                                line.startMs?.let(onSeek)
                            }
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                scaleX = lineScale
                                scaleY = lineScale
                            }
                            .then(if (lineBlur > 0.dp) Modifier.blur(lineBlur) else Modifier)
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .width(5.dp)
                                .height(48.dp)
                                .graphicsLayer {
                                    scaleX = markerProgress
                                    alpha = markerProgress
                                }
                                .clip(RoundedCornerShape(5.dp))
                                .background(LocalAccentBrush.current),
                        )
                        Spacer(Modifier.width(12.dp))

                        if (isActive && lyrics.synced) {
                            LyricsWordByWordText(
                                text = line.text,
                                style = textStyle,
                                dimColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.36f),
                                activeColor = MaterialTheme.colorScheme.primary,
                                sweep = sweep,
                            )
                        } else {
                            Text(
                                text = line.text,
                                style = textStyle,
                                color = textColor,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsWordByWordText(
    text: String,
    style: TextStyle,
    dimColor: Color,
    activeColor: Color,
    sweep: WordSweep?,
    modifier: Modifier = Modifier,
) {
    var textLayout by remember(text, style) { mutableStateOf<TextLayoutResult?>(null) }
    val featherPx = with(LocalDensity.current) { 20.dp.toPx() }

    Box(modifier = modifier) {
        Text(
            text = text,
            style = style,
            color = dimColor,
            onTextLayout = { textLayout = it },
        )
        if (sweep != null) {
            Text(
                text = text,
                style = style,
                color = activeColor,
                modifier = Modifier
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        val layout = textLayout ?: return@drawWithContent
                        drawWordSweepMask(layout, sweep, featherPx) {
                            drawContent()
                        }
                    },
            )
        }
    }
}

private fun DrawScope.drawWordSweepMask(
    layout: TextLayoutResult,
    sweep: WordSweep,
    featherPx: Float,
    drawTextLayer: () -> Unit,
) {
    val lineCount = layout.lineCount
    val textLen = layout.layoutInput.text.length
    val width = size.width
    val height = size.height
    if (lineCount == 0 || textLen == 0 || width <= 0f || height <= 0f) return

    val safeStart = sweep.activeStartChar.coerceIn(0, textLen - 1)
    val safeEnd = sweep.activeEndChar.coerceIn(safeStart, textLen - 1)
    val targetLine = layout.getLineForOffset(safeStart).coerceIn(0, lineCount - 1)
    val endLine = layout.getLineForOffset(safeEnd).coerceIn(targetLine, lineCount - 1)
    val startBox = layout.getBoundingBox(safeStart)
    val endBox = layout.getBoundingBox(safeEnd)
    val xStart = minOf(startBox.left, endBox.left).coerceIn(0f, width)
    val xEnd = if (endLine == targetLine) {
        maxOf(startBox.right, endBox.right).coerceIn(xStart, width)
    } else {
        layout.getLineRight(targetLine).coerceIn(xStart, width)
    }
    val sweepX = xStart + (xEnd - xStart) * sweep.wordFraction.coerceIn(0f, 1f)
    val lineTop = layout.getLineTop(targetLine)
    val lineBottom = layout.getLineBottom(targetLine)
    val lineEndChar = layout.getLineEnd(targetLine, visibleEnd = true) - 1

    drawTextLayer()

    if (targetLine + 1 < lineCount) {
        val clearTop = layout.getLineTop(targetLine + 1)
        drawRect(
            color = Color.Transparent,
            topLeft = androidx.compose.ui.geometry.Offset(0f, clearTop),
            size = androidx.compose.ui.geometry.Size(width, (height - clearTop).coerceAtLeast(0f)),
            blendMode = BlendMode.Clear,
        )
    }

    val fullyLitLine = sweep.wordFraction >= 1f && endLine == targetLine && safeEnd >= lineEndChar
    if (!fullyLitLine) {
        val fadeStart = ((sweepX - featherPx * 0.45f) / width).coerceIn(0f, 0.998f)
        val fadeEnd = ((sweepX + featherPx * 0.55f) / width).coerceIn(fadeStart + 0.001f, 1f)
        drawRect(
            brush = Brush.horizontalGradient(
                0f to Color.Black,
                fadeStart to Color.Black,
                fadeEnd to Color.Transparent,
                1f to Color.Transparent,
                startX = 0f,
                endX = width,
            ),
            topLeft = androidx.compose.ui.geometry.Offset(0f, lineTop),
            size = androidx.compose.ui.geometry.Size(width, (lineBottom - lineTop).coerceAtLeast(0f)),
            blendMode = BlendMode.DstIn,
        )
    }
}

@Composable
private fun rememberSmoothPositionMs(
    lyrics: Lyrics,
    positionMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
): Long {
    var smoothPosMs by remember(lyrics) { mutableLongStateOf(positionMs) }
    LaunchedEffect(lyrics, positionMs, isPlaying, playbackSpeed) {
        val drift = smoothPosMs - positionMs
        val shouldSnap = !isPlaying || drift < -40L || drift > 450L
        if (shouldSnap) {
            smoothPosMs = positionMs
        }
        if (!isPlaying || !lyrics.synced) return@LaunchedEffect
        val anchorPos = maxOf(positionMs, smoothPosMs)
        val anchorNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val elapsedMs = (now - anchorNanos) / 1_000_000L
                smoothPosMs = anchorPos + (elapsedMs * playbackSpeed.coerceAtLeast(0.25f)).toLong()
            }
        }
    }
    return smoothPosMs
}

@Composable
private fun rememberUserBrowsingState(listState: LazyListState): Boolean {
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    var userBrowsing by remember { mutableStateOf(false) }
    LaunchedEffect(isDragged) {
        if (isDragged) {
            userBrowsing = true
        } else if (userBrowsing) {
            delay(2_200L)
            userBrowsing = false
        }
    }
    return userBrowsing
}

@Composable
private fun AutoScrollToActiveLine(
    listState: LazyListState,
    active: Int,
    userBrowsing: Boolean,
    anchorFraction: Float,
) {
    val density = LocalDensity.current
    LaunchedEffect(active, userBrowsing) {
        if (userBrowsing) return@LaunchedEffect
        if (active <= 0) {
            listState.animateScrollToItem(0, 0)
            return@LaunchedEffect
        }
        var viewportHeight =
            listState.layoutInfo.viewportEndOffset - listState.layoutInfo.viewportStartOffset
        if (viewportHeight <= 0) {
            snapshotFlow { listState.layoutInfo.viewportEndOffset - listState.layoutInfo.viewportStartOffset }
                .first { it > 0 }
            viewportHeight =
                listState.layoutInfo.viewportEndOffset - listState.layoutInfo.viewportStartOffset
        }
        val activeItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == active }
        val itemSize = activeItem?.size
            ?: listState.layoutInfo.visibleItemsInfo.firstOrNull()?.size
            ?: with(density) { 56.dp.roundToPx() }
        val offset = if (anchorFraction >= 0.45f) {
            -((viewportHeight - itemSize) / 2)
        } else {
            -((viewportHeight * anchorFraction).roundToInt())
        }
        listState.animateScrollToItem(active, offset)
    }
}

private fun Modifier.edgeFadeMask(
    topFadePx: Float,
    bottomFadePx: Float,
    topFadeAlpha: Float,
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val h = size.height
        if (h <= 0f) return@drawWithContent
        val topRatio = ((topFadePx / h) * topFadeAlpha).coerceIn(0f, 0.35f)
        val bottomRatio = ((h - bottomFadePx) / h).coerceIn(0.60f, 1f)
        if (topRatio > 0.001f) {
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    (topRatio * 0.35f) to Color.Black.copy(alpha = 0.25f),
                    topRatio to Color.Black,
                    bottomRatio to Color.Black,
                    (bottomRatio + (1f - bottomRatio) * 0.5f) to Color.Black.copy(alpha = 0.42f),
                    1.0f to Color.Transparent,
                ),
                blendMode = BlendMode.DstIn,
            )
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.Black,
                    bottomRatio to Color.Black,
                    (bottomRatio + (1f - bottomRatio) * 0.5f) to Color.Black.copy(alpha = 0.42f),
                    1.0f to Color.Transparent,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
    }

package com.sipun.sonora.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sipun.sonora.domain.Song
import com.sipun.sonora.feature.sorting.SongSortOption
import com.sipun.sonora.ui.theme.LocalLiquidGlassEnabled
import com.sipun.sonora.ui.theme.rememberGlassOverlayTint
import com.sipun.sonora.ui.theme.sonoraGlassSurface
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.Normalizer
import kotlin.math.roundToInt

internal const val MIN_SONGS_FOR_INDEX_RAIL = 10
internal const val MIN_BUCKETS_FOR_INDEX_RAIL = 3
internal val SongIndexRailReservedEndPadding = 26.dp

private val TeardropPopupSize = 62.dp
private val TeardropPopupShape = RoundedCornerShape(
    topStart = 31.dp,
    topEnd = 31.dp,
    bottomStart = 31.dp,
    bottomEnd = 6.dp,
)

@Immutable
internal data class SongIndexBucket(
    val label: String,
    val firstIndex: Int,
    val count: Int,
)

@Stable
internal class SongIndexRailPopupState {
    var visible by mutableStateOf(false)
    var label by mutableStateOf("")
    var anchorXInRoot by mutableFloatStateOf(0f)
    var anchorYInRoot by mutableFloatStateOf(0f)

    fun show(label: String, anchorXInRoot: Float, anchorYInRoot: Float) {
        this.label = label
        this.anchorXInRoot = anchorXInRoot
        this.anchorYInRoot = anchorYInRoot
        visible = true
    }

    fun hide() {
        visible = false
    }
}

internal fun buildSongIndexBuckets(
    songs: List<Song>,
    sortOption: SongSortOption,
): List<SongIndexBucket> {
    if (songs.isEmpty()) return emptyList()
    val selector: (Song) -> String = when (sortOption) {
        SongSortOption.TITLE_ASC, SongSortOption.TITLE_DESC -> Song::title
        SongSortOption.ARTIST_ASC, SongSortOption.ARTIST_DESC -> Song::artist
        SongSortOption.ALBUM_ASC, SongSortOption.ALBUM_DESC -> Song::album
        SongSortOption.RECENTLY_ADDED, SongSortOption.RECENTLY_PLAYED -> return emptyList()
    }

    val buckets = mutableListOf<SongIndexBucket>()
    var currentLabel: String? = null
    var firstIndex = 0
    var count = 0

    songs.forEachIndexed { index, song ->
        val label = songIndexLetter(selector(song))
        if (label != currentLabel) {
            currentLabel?.let { prev ->
                buckets += SongIndexBucket(prev, firstIndex, count)
            }
            currentLabel = label
            firstIndex = index
            count = 1
        } else {
            count++
        }
    }
    currentLabel?.let { prev ->
        buckets += SongIndexBucket(prev, firstIndex, count)
    }
    return buckets
}

internal fun songIndexLetter(raw: String): String {
    val firstChar = Normalizer.normalize(raw, Normalizer.Form.NFKC)
        .firstOrNull { ch ->
            !ch.isWhitespace() && Character.getType(ch.code) != Character.FORMAT.toInt()
        }
        ?: return "#"
    val upper = firstChar.uppercaseChar()
    return if (upper in 'A'..'Z') upper.toString() else "#"
}

internal fun indexForDragFraction(fraction: Float, itemCount: Int): Int {
    if (itemCount <= 0) return 0
    return (fraction.coerceIn(0f, 1f) * itemCount).toInt().coerceIn(0, itemCount - 1)
}

internal fun activeBucketForItemIndex(
    firstVisibleSongIndex: Int,
    buckets: List<SongIndexBucket>,
): Int {
    if (buckets.isEmpty()) return 0
    val clamped = firstVisibleSongIndex.coerceAtLeast(0)
    val match = buckets.indexOfLast { it.firstIndex <= clamped }
    return if (match >= 0) match else 0
}

internal fun shouldShowAlphabetRail(
    songCount: Int,
    buckets: List<SongIndexBucket>,
): Boolean = songCount >= MIN_SONGS_FOR_INDEX_RAIL && buckets.size >= MIN_BUCKETS_FOR_INDEX_RAIL

@Composable
internal fun SongIndexRail(
    songCount: Int,
    buckets: List<SongIndexBucket>,
    firstVisibleSongIndex: Int,
    onJumpToSongIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    popupState: SongIndexRailPopupState? = null,
) {
    val showLetters = shouldShowAlphabetRail(songCount, buckets)
    val showPlainThumb = !showLetters && songCount >= MIN_SONGS_FOR_INDEX_RAIL
    if (!showLetters && !showPlainThumb) return

    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val localPopupState = remember { SongIndexRailPopupState() }
    val activePopupState = popupState ?: localPopupState

    DisposableEffect(activePopupState) {
        onDispose {
            activePopupState.hide()
        }
    }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubbedBucketIndex by remember { mutableIntStateOf(0) }
    var hideJob by remember { mutableStateOf<Job?>(null) }
    var railOriginX by remember { mutableFloatStateOf(0f) }
    var railOriginY by remember { mutableFloatStateOf(0f) }
    var railHeightPx by remember { mutableFloatStateOf(1f) }
    var thumbFraction by remember { mutableFloatStateOf(0f) }

    val activeBucketIndex = if (isScrubbing && showLetters) {
        scrubbedBucketIndex.coerceIn(0, (buckets.size - 1).coerceAtLeast(0))
    } else {
        activeBucketForItemIndex(firstVisibleSongIndex, buckets)
    }

    val scrollFraction = if (isScrubbing && !showLetters) {
        thumbFraction
    } else if (songCount > 1) {
        (firstVisibleSongIndex.toFloat() / (songCount - 1).toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    fun dispatchDrag(localY: Float, commitHaptic: Boolean) {
        val fraction = (localY / railHeightPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
        if (showLetters) {
            val idx = indexForDragFraction(fraction, buckets.size)
            val changed = idx != scrubbedBucketIndex || !isScrubbing
            scrubbedBucketIndex = idx
            val bucket = buckets[idx]
            if (changed) {
                if (commitHaptic) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onJumpToSongIndex(bucket.firstIndex)
            }
            val popupCenterY = railOriginY + localY.coerceIn(0f, railHeightPx)
            activePopupState.show(
                label = bucket.label,
                anchorXInRoot = railOriginX,
                anchorYInRoot = popupCenterY,
            )
        } else {
            thumbFraction = fraction
            val targetIndex = indexForDragFraction(fraction, songCount)
            onJumpToSongIndex(targetIndex)
        }
    }

    fun finishDrag() {
        hideJob?.cancel()
        hideJob = scope.launch {
            delay(300L)
            isScrubbing = false
            activePopupState.hide()
        }
    }

    Box(modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(28.dp)
                .systemGestureExclusion()
                .testTag(if (showLetters) "song_index_rail" else "song_scroll_thumb_rail")
                .semantics {
                    contentDescription = if (showLetters) "Alphabet index rail" else "Fast scroll rail"
                }
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    railOriginX = pos.x
                    railOriginY = pos.y
                    railHeightPx = coords.size.height.toFloat().coerceAtLeast(1f)
                }
                .pointerInput(showLetters, buckets, songCount) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        hideJob?.cancel()
                        isScrubbing = true
                        dispatchDrag(down.position.y, commitHaptic = true)
                        drag(down.id) { change ->
                            change.consume()
                            dispatchDrag(change.position.y, commitHaptic = true)
                        }
                        finishDrag()
                    }
                },
            contentAlignment = Alignment.CenterEnd,
        ) {
            if (showLetters) {
                val letterFontSize = when {
                    buckets.size > 22 -> 8.5.sp
                    buckets.size > 16 -> 9.5.sp
                    else -> 10.5.sp
                }
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(20.dp)
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    buckets.forEachIndexed { index, bucket ->
                        val active = index == activeBucketIndex
                        val color = when {
                            active && isScrubbing -> MaterialTheme.colorScheme.primary
                            active -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
                        }
                        Text(
                            text = bucket.label,
                            fontSize = letterFontSize,
                            lineHeight = letterFontSize,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                            color = color,
                            maxLines = 1,
                        )
                    }
                }
            } else {
                val thumbHeight = 46.dp
                val trackPx = with(density) { (maxHeight - thumbHeight).coerceAtLeast(0.dp).toPx() }
                val thumbColor = if (isScrubbing) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 4.dp)
                        .offset { IntOffset(0, (scrollFraction * trackPx).roundToInt()) }
                        .width(if (isScrubbing) 6.dp else 4.dp)
                        .height(thumbHeight)
                        .clip(CircleShape)
                        .background(thumbColor),
                )
            }
        }

        if (popupState == null) {
            SongIndexTeardropPopupHost(
                state = localPopupState,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
internal fun SongIndexTeardropPopupHost(
    state: SongIndexRailPopupState,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var hostOriginX by remember { mutableFloatStateOf(0f) }
    var hostOriginY by remember { mutableFloatStateOf(0f) }
    var hostHeightPx by remember { mutableFloatStateOf(0f) }

    val scale by animateFloatAsState(
        targetValue = if (state.visible) 1f else 0.76f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "index_popup_scale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (state.visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (state.visible) 110 else 160),
        label = "index_popup_alpha",
    )

    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            val pos = coords.positionInRoot()
            hostOriginX = pos.x
            hostOriginY = pos.y
            hostHeightPx = coords.size.height.toFloat()
        },
    ) {
        if (alpha > 0.01f && state.label.isNotEmpty()) {
            val popupPx = with(density) { TeardropPopupSize.toPx() }
            val gapPx = with(density) { 12.dp.toPx() }
            val xPx = (state.anchorXInRoot - hostOriginX - popupPx - gapPx).coerceAtLeast(0f)
            val maxY = (hostHeightPx - popupPx).coerceAtLeast(0f)
            val yPx = (state.anchorYInRoot - hostOriginY - popupPx / 2f).coerceIn(0f, maxY)
            val glassEnabled = LocalLiquidGlassEnabled.current
            val glassTint = rememberGlassOverlayTint()

            Box(
                modifier = Modifier
                    .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                    .size(TeardropPopupSize)
                    .graphicsLayer {
                        this.alpha = alpha
                        scaleX = scale
                        scaleY = scale
                        rotationZ = -45f
                    }
                    .sonoraGlassSurface(
                        shape = TeardropPopupShape,
                        tint = glassTint,
                        fallbackBackground = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                            alpha = if (glassEnabled) 0.94f else 0.98f,
                        ),
                    )
                    .testTag("song_index_popup"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = state.label,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        rotationZ = 45f
                    },
                )
            }
        }
    }
}

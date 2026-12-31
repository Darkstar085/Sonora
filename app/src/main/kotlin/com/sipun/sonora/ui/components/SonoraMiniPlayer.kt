package com.sipun.sonora.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sipun.sonora.R
import com.sipun.sonora.player.PlayerController
import com.sipun.sonora.ui.theme.LocalAccentBrush
import com.sipun.sonora.ui.theme.isDarkUi
import com.sipun.sonora.ui.theme.sonoraGlassSurface
import com.sipun.sonora.ui.theme.sonoraPressScale

internal fun miniPlayerTideStops(
    progress: Float,
    accent: Color,
    isDark: Boolean,
): Array<Pair<Float, Color>> {
    val p = progress.coerceIn(0f, 1f)
    val startAlpha = if (isDark) 0.28f else 0.22f
    val bodyAlpha = if (isDark) 0.22f else 0.17f
    val edgeAlpha = if (isDark) 0.08f else 0.06f
    return arrayOf(
        0f to accent.copy(alpha = startAlpha),
        (p - 0.12f).coerceIn(0f, 1f) to accent.copy(alpha = bodyAlpha),
        p to accent.copy(alpha = edgeAlpha),
        (p + 0.08f).coerceIn(0f, 1f) to Color.Transparent,
    )
}

@Composable
fun SonoraMiniPlayer(
    playerController: PlayerController,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by playerController.state.collectAsStateWithLifecycle()
    val song = state.currentSong ?: return
    val progress = animateFloatAsState(
        targetValue = if (state.durationMs > 0L) (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(
            0f,
            1f
        ) else 0f,
        animationSpec = tween(140),
        label = "mini_player_progress",
    ).value

    val barShape = RoundedCornerShape(24.dp)
    val barInteraction = remember { MutableInteractionSource() }
    val primaryColor = MaterialTheme.colorScheme.primary
    val isDark = isDarkUi()
    Box(
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .animateContentSize()
            .padding(horizontal = 12.dp)
            .sonoraPressScale(barInteraction, 0.975f)
            .sonoraGlassSurface(
                shape = barShape,
                interactive = true,
                interactionSource = barInteraction,
                fallbackBackground = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            )
            .clip(barShape)
            .drawBehind {
                if (progress > 0.002f) {
                    val stops = miniPlayerTideStops(progress, primaryColor, isDark)
                    drawRect(brush = Brush.horizontalGradient(colorStops = stops))
                }
            }
            .clickable(
                interactionSource = barInteraction,
                indication = null,
                onClick = onOpenNowPlaying,
            ),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, top = 8.dp, end = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                SongArtworkImage(
                    song = song,
                    modifier = Modifier.fillMaxSize(),
                    artworkData = state.artworkData,
                )
            }

            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            ) {
                Text(
                    song.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    song.artist,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = playerController::skipPrevious,
                enabled = state.hasPrevious || state.positionMs > 3_000L,
            ) {
                Icon(
                    Icons.Default.SkipPrevious,
                    stringResource(R.string.playback_previous),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(
                onClick = playerController::togglePlayPause,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(LocalAccentBrush.current),
            ) {
                AnimatedContent(
                    targetState = state.isPlaying,
                    label = "mini_player_play_pause",
                ) { playing ->
                    Icon(
                        if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        stringResource(if (playing) R.string.playback_pause else R.string.playback_play),
                        modifier = Modifier.size(26.dp),
                        tint = Color.White,
                    )
                }
            }
            IconButton(
                onClick = playerController::skipNext,
                enabled = state.hasNext,
            ) {
                Icon(
                    Icons.Default.SkipNext,
                    stringResource(R.string.playback_next),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

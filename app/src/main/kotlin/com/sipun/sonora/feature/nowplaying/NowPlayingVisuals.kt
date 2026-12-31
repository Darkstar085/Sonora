@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.sipun.sonora.feature.nowplaying

import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import androidx.core.net.toUri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.sipun.sonora.R
import com.sipun.sonora.ui.theme.LocalAccentBrush
import com.sipun.sonora.ui.theme.accentGradientTint
import com.sipun.sonora.ui.theme.isDarkUi

@Composable
internal fun FavoriteQuickAction(
    favorite: Boolean,
    composition: com.airbnb.lottie.LottieComposition?,
    isPlaying: Boolean,
    progress: Float,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.width(78.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(54.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isPlaying && composition != null) {
                        LottieAnimation(
                            composition = composition,
                            progress = { progress },
                            modifier = Modifier.size(46.dp),
                        )
                    } else {
                        Icon(
                            if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            stringResource(
                                if (favorite) R.string.remove_from_favorites else R.string.add_to_favorites
                            ),
                            tint = Color.White,
                            modifier = Modifier.accentGradientTint(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExpressiveSeekBar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    enabled: Boolean,
    onSeek: (Long) -> Unit,
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var isPressed by remember { mutableStateOf(false) }
    val thumbLift by animateFloatAsState(
        targetValue = if (isPressed || dragFraction != null) 1f else 0f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "seek_thumb_lift",
    )
    val progress = dragFraction ?: if (durationMs > 0) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress = if (dragFraction != null) {
        progress
    } else {
        animateFloatAsState(
            targetValue = progress,
            animationSpec = tween(220),
            label = "expressive_seek_progress",
        ).value
    }
    val wavePhase = if (isPlaying) {
        rememberInfiniteTransition(label = "seekbar_wave").animateFloat(
            initialValue = 0f,
            targetValue = (2f * kotlin.math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(3_000, easing = LinearEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
            ),
            label = "seekbar_wave_phase",
        ).value
    } else {
        0f
    }
    val accentBrush = LocalAccentBrush.current
    val primary = if (isPlaying) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f)

    Column(Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .pointerInput(enabled, durationMs) {
                    if (!enabled) return@pointerInput
                    detectTapGestures(
                        onPress = {
                            isPressed = true
                            tryAwaitRelease()
                            isPressed = false
                        },
                        onTap = { offset ->
                            val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                            onSeek((fraction * durationMs).toLong())
                        },
                    )
                }
                .pointerInput(enabled, durationMs) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            dragFraction?.let { onSeek((it * durationMs).toLong()) }
                            dragFraction = null
                        },
                        onDragCancel = { dragFraction = null },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val centerY = size.height / 2f
                val trackStart = 0f
                val trackEnd = size.width
                val thumbX = trackStart + (trackEnd - trackStart) * animatedProgress

                val wavePath = androidx.compose.ui.graphics.Path()
                val waveLength = 34.dp.toPx()
                val amplitude = 3.dp.toPx()
                val angularLength = (2f * kotlin.math.PI).toFloat()
                val startPhase = (trackStart / waveLength) * angularLength + wavePhase
                val startY = centerY + kotlin.math.sin(startPhase) * amplitude
                wavePath.moveTo(trackStart, startY)
                var x = trackStart + 2.dp.toPx()
                while (x <= thumbX) {
                    val phase = (x / waveLength) * angularLength + wavePhase
                    wavePath.lineTo(
                        x,
                        centerY + kotlin.math.sin(phase) * amplitude,
                    )
                    x += 2.dp.toPx()
                }
                if (thumbX > trackStart) {
                    drawPath(
                        path = wavePath,
                        brush = if (isPlaying) accentBrush else androidx.compose.ui.graphics.SolidColor(
                            primary
                        ),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 3.dp.toPx(),
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                            join = androidx.compose.ui.graphics.StrokeJoin.Round,
                        ),
                    )
                }

                if (thumbX < trackEnd) {
                    drawLine(
                        color = track,
                        start = androidx.compose.ui.geometry.Offset(thumbX, centerY),
                        end = androidx.compose.ui.geometry.Offset(trackEnd, centerY),
                        strokeWidth = 3.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    )
                }

                val thumbHalfH = (9.dp + 5.dp * thumbLift).toPx()
                val thumbStroke = (3.dp + 1.8.dp * thumbLift).toPx()
                if (thumbLift > 0.02f) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f * thumbLift),
                        radius = (14.dp * thumbLift).toPx(),
                        center = androidx.compose.ui.geometry.Offset(thumbX, centerY),
                    )
                }
                drawLine(
                    brush = if (isPlaying) accentBrush else androidx.compose.ui.graphics.SolidColor(
                        primary
                    ),
                    start = androidx.compose.ui.geometry.Offset(thumbX, centerY - thumbHalfH),
                    end = androidx.compose.ui.geometry.Offset(thumbX, centerY + thumbHalfH),
                    strokeWidth = thumbStroke,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
            }
        }
    }
}

internal data class AudioInfo(
    val bitrate: String,
    val format: String,
    val sampleRate: String,
    val bitDepthLabel: String? = null,
)

internal fun loadAudioInfo(context: android.content.Context, uriString: String): AudioInfo? {
    val uri = uriString.toUri()
    val dash = context.getString(R.string.placeholder_dash)
    return runCatching {
        val retriever = MediaMetadataRetriever()
        val extractor = MediaExtractor()
        try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                retriever.setDataSource(descriptor.fileDescriptor)
                extractor.setDataSource(descriptor.fileDescriptor)

                val mimeType =
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                var bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                    ?.toLongOrNull()?.takeIf { it > 0 }
                var sampleRate = 0

                for (index in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(index)
                    if (format.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) {
                        if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (bitrate == null && format.containsKey(MediaFormat.KEY_BIT_RATE)) {
                            bitrate = format.getInteger(MediaFormat.KEY_BIT_RATE).toLong()
                                .takeIf { it > 0 }
                        }
                        break
                    }
                }

                AudioInfo(
                    bitrate = bitrate?.div(1000)?.takeIf { it > 0 }?.let {
                        context.getString(R.string.audio_bitrate_kbps, it)
                    } ?: dash,
                    format = audioFormatLabel(context, mimeType),
                    sampleRate = if (sampleRate > 0) {
                        val khz = sampleRate / 1000f
                        val formattedKhz = if (khz % 1f == 0f) {
                            khz.toInt().toString()
                        } else {
                            khz.toString()
                        }
                        context.getString(R.string.audio_sample_rate_khz, formattedKhz)
                    } else {
                        dash
                    },
                    bitDepthLabel = runCatching {
                        val ext = mimeType?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "tmp"
                        val temp = java.io.File.createTempFile("sonora-hdr-", ".$ext", context.cacheDir)
                        try {
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                temp.outputStream().use { output -> input.copyTo(output) }
                            }
                            val props = org.jaudiotagger.kt.AudioTagger.read(kotlinx.io.files.Path(temp.absolutePath)).properties
                            when {
                                props.isLossless && props.bitsPerSample > 0 -> "${props.bitsPerSample}-bit"
                                props.bitRate > 0 -> if (props.isVariableBitRate) "VBR" else "CBR"
                                else -> null
                            }
                        } finally {
                            temp.delete()
                        }
                    }.getOrNull(),
                )
            }
        } finally {
            extractor.release()
            retriever.release()
        }
    }.getOrNull()
}

internal fun audioFormatLabel(context: android.content.Context, mimeType: String?): String =
    when (mimeType?.lowercase()) {
        "audio/mpeg" -> "MP3"
        "audio/alac" -> "ALAC"
        "audio/mp4", "audio/x-m4a" -> "M4A"
        "audio/flac" -> "FLAC"
        "audio/ogg", "audio/vorbis" -> "OGG"
        "audio/wav", "audio/x-wav" -> "WAV"
        "audio/aac", "audio/aacp" -> "AAC"
        "audio/opus" -> "OPUS"
        else -> mimeType?.substringAfterLast('/')?.uppercase()?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.audio_format_default)
    }

@Composable
internal fun AudioInfoPill(
    info: AudioInfo,
    modifier: Modifier = Modifier,
    overGlass: Boolean = false,
) {
    val isDark = isDarkUi()
    val containerColor = when {
        overGlass && isDark -> Color.Black.copy(alpha = 0.26f)
        overGlass -> Color.White.copy(alpha = 0.48f)
        isDark -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f)
    }
    val borderColor = when {
        overGlass && isDark -> Color.White.copy(alpha = 0.18f)
        overGlass -> Color.White.copy(alpha = 0.58f)
        isDark -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        tonalElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(0.85.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AudioInfoItem(Icons.Default.MusicNote, info.bitrate)
            AudioInfoDivider()
            AudioInfoItem(Icons.Default.Description, info.format)
            AudioInfoDivider()
            AudioInfoItem(Icons.Default.GraphicEq, info.sampleRate)
            if (!info.bitDepthLabel.isNullOrBlank()) {
                AudioInfoDivider()
                AudioInfoItem(Icons.Default.HighQuality, info.bitDepthLabel)
            }
        }
    }
}

@Composable
internal fun AudioInfoItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(13.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
internal fun AudioInfoDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(14.dp)
            .background(
                MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDarkUi()) 0.16f else 0.14f),
            ),
    )
}

package com.sipun.sonora.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sipun.sonora.R
import com.sipun.sonora.data.media.AudioTechnicalInfo
import com.sipun.sonora.data.media.SongTechnicalDetails
import com.sipun.sonora.domain.Song
import com.sipun.sonora.feature.nowplaying.formatPlaybackTime
import com.sipun.sonora.ui.theme.ConcentricPillButton
import com.sipun.sonora.ui.theme.PillVariant
import com.sipun.sonora.ui.theme.SonoraHostedGlassDialog
import com.sipun.sonora.ui.theme.rememberAlphaHairlineColor
import com.sipun.sonora.ui.theme.rememberGlassInnerColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun SongInfoDialog(
    song: Song,
    onDismiss: () -> Unit,
    initialDetails: SongTechnicalDetails? = null,
    fallbackDurationMs: Long = 0L,
    fallbackBitDepth: Int = 0,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    var details by remember(song.id) { mutableStateOf(initialDetails) }
    var loading by remember(song.id) { mutableStateOf(initialDetails == null) }
    val copiedMessage = stringResource(R.string.song_info_path_copied)
    val dash = stringResource(R.string.placeholder_dash)

    LaunchedEffect(song.id) {
        if (initialDetails == null) {
            details = AudioTechnicalInfo.readDetails(context, song)
            loading = false
        }
    }

    val d = details
    val frontArtBytes = d?.artworks?.firstOrNull { it.pictureType == AudioTechnicalInfo.PICTURE_TYPE_FRONT }?.data
        ?: d?.artworks?.firstOrNull()?.data
    val formatBadge = d?.format?.takeIf { it.isNotBlank() }?.let { raw ->
        AudioTechnicalInfo.normalizeDisplayFormat(raw, d.encodingType, d.filePath, d.isLossless)
    } ?: song.folder?.substringAfterLast('.', "")?.uppercase(Locale.US)?.takeIf { it.length in 2..5 }
    val resolvedDurationMs = listOf(song.durationMs, d?.durationMs ?: 0L, fallbackDurationMs)
        .firstOrNull { it > 0L } ?: 0L
    val durationText = if (resolvedDurationMs > 0L) formatPlaybackTime(resolvedDurationMs) else dash
    val resolvedBitDepth = if (fallbackBitDepth > 0 && formatBadge == "ALAC") {
        fallbackBitDepth
    } else {
        d?.bitsPerSample ?: 0
    }
    val sizeText = d?.let { AudioTechnicalInfo.formatFileSize(it.fileSizeBytes) } ?: dash
    val bitrateText = d?.bitRateKbps?.takeIf { it > 0 }?.let { "$it kbps" } ?: dash
    val sampleRateText = d?.sampleRateHz?.takeIf { it > 0 }?.let {
        val khz = it / 1000f
        if (khz % 1f == 0f) "${khz.toInt()} kHz" else "$khz kHz"
    }

    SonoraHostedGlassDialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    SongArtworkImage(
                        song = song,
                        artworkData = frontArtBytes,
                        contentDescription = song.title,
                        modifier = Modifier.size(48.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOf(song.artist, song.album).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!formatBadge.isNullOrBlank()) {
                    Text(
                        text = formatBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape)
                            .border(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), CircleShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InfoStatTile(stringResource(R.string.song_info_duration), durationText, Modifier.weight(1f))
                InfoStatTile(stringResource(R.string.song_info_size), sizeText, Modifier.weight(1f))
                InfoStatTile(stringResource(R.string.song_info_bitrate), bitrateText, Modifier.weight(1f))
            }

            if (loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.5.dp,
                    )
                }
            } else if (d != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val formatLabel = buildString {
                        append(formatBadge?.takeIf { it.isNotBlank() } ?: dash)
                        if (d.isLossless) append(" • Lossless")
                    }
                    val bitDepthLabel = buildList {
                        if (resolvedBitDepth > 0) add("${resolvedBitDepth}-bit")
                        if (!sampleRateText.isNullOrBlank()) add(sampleRateText)
                    }.joinToString(" • ").ifBlank { dash }
                    val channelsLabel = buildList {
                        if (d.channels > 0) add(AudioTechnicalInfo.formatChannels(d.channels))
                        if (d.bitRateKbps > 0) add(if (d.isVariableBitRate) "VBR" else "CBR")
                    }.joinToString(" • ").ifBlank { dash }
                    val replayGainLabel = AudioTechnicalInfo.formatReplayGainLabel(d.replayGain)

                    InfoGroupedCard(
                        buildList {
                            add(stringResource(R.string.song_info_format) to formatLabel)
                            val qualityLabel = if (resolvedBitDepth > 0) {
                                stringResource(R.string.song_info_bit_depth)
                            } else {
                                stringResource(R.string.song_info_sample_rate)
                            }
                            add(qualityLabel to bitDepthLabel)
                            add(stringResource(R.string.song_info_channels) to channelsLabel)
                            if (d.encodingType.isNotBlank()) {
                                add(stringResource(R.string.song_info_encoder) to d.encodingType)
                            }
                            if (replayGainLabel != null) {
                                add(stringResource(R.string.song_info_replaygain) to replayGainLabel)
                            }
                        },
                    )

                    val artworksSummary = if (d.artworks.isNotEmpty()) {
                        val first = d.artworks.first()
                        val dims = if (first.width > 0 && first.height > 0) " • ${first.width}×${first.height}" else ""
                        val slotWord = if (d.artworks.size == 1) "1 slot" else "${d.artworks.size} slots"
                        slotWord + dims
                    } else {
                        "None"
                    }
                    val trackYear = buildList {
                        d.track?.takeIf { it > 0 }?.let { add("#$it") }
                        d.disc?.takeIf { it > 1 }?.let { add("Disc $it") }
                        d.year?.takeIf { it > 0 }?.let { add(it.toString()) }
                    }.joinToString(" • ").ifBlank { null }
                    val addedDate = d.dateAddedSeconds.takeIf { it > 0L }?.let {
                        SimpleDateFormat("MMM d, yyyy", locale).format(Date(it * 1_000L))
                    }
                    val displayPath = d.filePath.ifBlank { song.folder.orEmpty() }

                    InfoGroupedCard(
                        rows = buildList {
                            add(stringResource(R.string.song_info_lyrics) to d.lyricsStatus)
                            add(stringResource(R.string.song_info_artworks) to artworksSummary)
                            if (trackYear != null) add(stringResource(R.string.song_info_track_year) to trackYear)
                            if (addedDate != null) add(stringResource(R.string.song_info_date_added) to addedDate)
                        },
                        footer = if (displayPath.isNotBlank()) {
                            {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.song_info_file_path),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = stringResource(R.string.action_copy),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable {
                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    clipboard.setPrimaryClip(ClipData.newPlainText("File path", displayPath))
                                                    Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    Text(
                                        text = displayPath,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else null,
                    )
                }
            }

            ConcentricPillButton(
                onClick = onDismiss,
                variant = PillVariant.Tonal,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.action_close))
            }
        }
    }
}

@Composable
private fun InfoStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(rememberGlassInnerColor(), shape)
            .border(0.75.dp, rememberAlphaHairlineColor(), shape)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun InfoGroupedCard(
    rows: List<Pair<String, String>>,
    footer: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(18.dp)
    val hairline = rememberAlphaHairlineColor()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(rememberGlassInnerColor(), shape)
            .border(0.75.dp, hairline, shape)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        rows.forEachIndexed { index, (label, value) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 10.dp),
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            if (index < rows.lastIndex || footer != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.75.dp)
                        .background(hairline),
                )
            }
        }
        if (footer != null) {
            Box(modifier = Modifier.padding(vertical = 7.dp)) {
                footer()
            }
        }
    }
}

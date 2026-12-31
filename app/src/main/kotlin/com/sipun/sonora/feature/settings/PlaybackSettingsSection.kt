package com.sipun.sonora.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sipun.sonora.R
import com.sipun.sonora.data.media.ReplayGainMode
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaybackSettingsSection(
    darkTheme: Boolean,
    resumePlayback: Boolean,
    onResumePlaybackChange: (Boolean) -> Unit,
    gaplessPlayback: Boolean,
    onGaplessPlaybackChange: (Boolean) -> Unit,
    crossfadeSeconds: Int,
    onCrossfadeChange: (Int) -> Unit,
    normalizeVolume: Boolean,
    onNormalizeVolumeChange: (Boolean) -> Unit,
    keepScreenAwake: Boolean,
    onKeepScreenAwakeChange: (Boolean) -> Unit,
    replayGainMode: ReplayGainMode = if (normalizeVolume) ReplayGainMode.TRACK else ReplayGainMode.OFF,
    onReplayGainModeChange: (ReplayGainMode) -> Unit = { onNormalizeVolumeChange(it != ReplayGainMode.OFF) },
    replayGainPreampDb: Float = 0f,
    onReplayGainPreampChange: (Float) -> Unit = {},
    autoEmbedLyrics: Boolean = false,
    onAutoEmbedLyricsChange: (Boolean) -> Unit = {},
) {
    SettingsGroupedCard {
        Text(
            text = stringResource(R.string.settings_section_playback),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        )
        SettingsRow(
            icon = Icons.AutoMirrored.Filled.VolumeUp,
            title = stringResource(R.string.settings_normalization),
            subtitle = stringResource(R.string.settings_normalization_detail),
            trailing = {
                PlaybackSwitch(
                    checked = replayGainMode != ReplayGainMode.OFF,
                    darkTheme = darkTheme,
                    onCheckedChange = { enabled ->
                        onReplayGainModeChange(if (enabled) ReplayGainMode.TRACK else ReplayGainMode.OFF)
                    },
                )
            },
        )
        AnimatedVisibility(
            visible = replayGainMode != ReplayGainMode.OFF,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f), CircleShape)
                        .border(0.75.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), CircleShape)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        ReplayGainMode.OFF to stringResource(R.string.replaygain_off),
                        ReplayGainMode.TRACK to stringResource(R.string.replaygain_track),
                        ReplayGainMode.ALBUM to stringResource(R.string.replaygain_album),
                    ).forEach { (mode, label) ->
                        val selected = replayGainMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    CircleShape,
                                )
                                .clickable { onReplayGainModeChange(mode) }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.replaygain_preamp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = String.format(Locale.US, "%+.1f dB", replayGainPreampDb),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                val preampState = rememberSyncedSliderState(replayGainPreampDb, -6f..6f)
                val preampInteraction = remember { MutableInteractionSource() }
                Slider(
                    state = preampState,
                    onValueChange = { onReplayGainPreampChange(((it * 2f).toInt()) / 2f) },
                    interactionSource = preampInteraction,
                    thumb = { SonoraPillSliderThumb(preampInteraction) },
                    track = { state ->
                        SonoraPillSliderTrack(fraction = ((state.value + 6f) / 12f).coerceIn(0f, 1f))
                    },
                )
            }
        }
        SettingsRow(
            icon = Icons.Default.Lyrics,
            title = stringResource(R.string.settings_auto_embed_lyrics),
            subtitle = stringResource(R.string.settings_auto_embed_lyrics_detail),
            trailing = {
                PlaybackSwitch(
                    checked = autoEmbedLyrics,
                    darkTheme = darkTheme,
                    onCheckedChange = onAutoEmbedLyricsChange,
                )
            },
        )
        SettingsRow(
            icon = Icons.Default.Visibility,
            title = stringResource(R.string.settings_keep_screen_awake),
            subtitle = stringResource(R.string.settings_keep_screen_awake_detail),
            trailing = {
                PlaybackSwitch(
                    checked = keepScreenAwake,
                    darkTheme = darkTheme,
                    onCheckedChange = onKeepScreenAwakeChange,
                )
            },
        )
        SettingsRow(
            icon = Icons.Default.PlayArrow,
            title = stringResource(R.string.settings_resume_playback),
            subtitle = stringResource(R.string.settings_resume_playback_detail),
            trailing = {
                PlaybackSwitch(
                    checked = resumePlayback,
                    darkTheme = darkTheme,
                    onCheckedChange = onResumePlaybackChange,
                )
            },
        )
        SettingsRow(
            icon = Icons.Default.AllInclusive,
            title = stringResource(R.string.settings_gapless_playback),
            subtitle = if (crossfadeSeconds > 0) {
                stringResource(R.string.settings_gapless_playback_overridden)
            } else {
                stringResource(R.string.settings_gapless_playback_detail)
            },
            trailing = {
                PlaybackSwitch(
                    checked = gaplessPlayback,
                    darkTheme = darkTheme,
                    onCheckedChange = onGaplessPlaybackChange,
                )
            },
        )
        CrossfadeSelector(
            seconds = crossfadeSeconds,
            onSecondsChange = onCrossfadeChange,
        )
    }
}

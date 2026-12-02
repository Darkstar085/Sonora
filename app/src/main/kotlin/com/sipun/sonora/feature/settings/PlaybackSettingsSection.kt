package com.sipun.sonora.feature.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sipun.sonora.R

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
                    checked = normalizeVolume,
                    darkTheme = darkTheme,
                    onCheckedChange = onNormalizeVolumeChange,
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

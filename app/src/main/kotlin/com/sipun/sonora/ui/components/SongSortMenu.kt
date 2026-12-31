package com.sipun.sonora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sipun.sonora.R
import com.sipun.sonora.domain.Song
import com.sipun.sonora.feature.sorting.SongSortOption
import com.sipun.sonora.feature.sorting.SongSortScope
import com.sipun.sonora.player.PlayerController
import com.sipun.sonora.ui.theme.ConcentricPillButton
import com.sipun.sonora.ui.theme.LocalGlassOverlayHost
import com.sipun.sonora.ui.theme.PillVariant
import com.sipun.sonora.ui.theme.SonoraFloatingGlassMenu
import com.sipun.sonora.ui.theme.SonoraMenuItem
import com.sipun.sonora.ui.theme.accentGradientTint

@Composable
fun SongSortButton(
    scope: SongSortScope,
    currentOption: SongSortOption,
    onOptionSelected: (SongSortOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(scope) { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf<Rect?>(null) }
    val overlayHost = LocalGlassOverlayHost.current
    val overlayOwner = remember(scope) { Any() }
    val sortTitle = stringResource(R.string.sort_by)
    val labels = SongSortOption.entries.associateWith { stringResource(it.labelRes) }
    val items = SongSortOption.entries.map { option ->
        SonoraMenuItem(
            icon = sortOptionIcon(option),
            label = labels.getValue(option),
            selected = option == currentOption,
            onClick = { onOptionSelected(option) },
        )
    }

    LaunchedEffect(expanded, overlayHost, anchorBounds, currentOption, sortTitle) {
        if (overlayHost != null) {
            if (expanded) {
                overlayHost.show(overlayOwner) {
                    SonoraFloatingGlassMenu(
                        quickActions = emptyList(),
                        items = items,
                        onDismiss = { expanded = false },
                        anchorRect = anchorBounds,
                        headerTitle = sortTitle,
                        headerIcon = Icons.AutoMirrored.Filled.Sort,
                    )
                }
            } else {
                overlayHost.clear(overlayOwner)
            }
        }
    }

    DisposableEffect(overlayHost) {
        onDispose { overlayHost?.clear(overlayOwner) }
    }

    IconButton(
        onClick = { expanded = true },
        modifier = modifier.onGloballyPositioned { anchorBounds = it.boundsInRoot() },
    ) {
        Icon(
            Icons.AutoMirrored.Filled.Sort,
            contentDescription = stringResource(R.string.sort_songs),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.accentGradientTint(),
        )
    }

    if (expanded && overlayHost == null) {
        SonoraFloatingGlassMenu(
            quickActions = emptyList(),
            items = items,
            onDismiss = { expanded = false },
            anchorRect = anchorBounds,
            headerTitle = sortTitle,
            headerIcon = Icons.AutoMirrored.Filled.Sort,
        )
    }
}

private fun sortOptionIcon(option: SongSortOption): ImageVector = when (option) {
    SongSortOption.TITLE_ASC -> Icons.Default.ArrowUpward
    SongSortOption.TITLE_DESC -> Icons.Default.ArrowDownward
    SongSortOption.ARTIST_ASC, SongSortOption.ARTIST_DESC -> Icons.Default.Person
    SongSortOption.ALBUM_ASC, SongSortOption.ALBUM_DESC -> Icons.Default.Album
    SongSortOption.RECENTLY_ADDED -> Icons.Default.AccessTime
    SongSortOption.RECENTLY_PLAYED -> Icons.Default.History
}

@Composable
fun SongCollectionControls(
    songs: List<Song>,
    playerController: PlayerController,
    onOpenNowPlaying: () -> Unit,
    scope: SongSortScope,
    currentOption: SongSortOption,
    onOptionSelected: (SongSortOption) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ConcentricPillButton(
            onClick = { playerController.playQueue(songs); onOpenNowPlaying() },
            variant = PillVariant.Primary,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
            )
            Text(stringResource(R.string.playback_play))
        }
        ConcentricPillButton(
            onClick = { playerController.playQueueShuffled(songs); onOpenNowPlaying() },
            variant = PillVariant.Tonal,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                Icons.Default.Shuffle,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(stringResource(R.string.playback_shuffle))
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f), CircleShape)
                .border(
                    0.85.dp,
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            SongSortButton(scope, currentOption, onOptionSelected)
        }
    }
}

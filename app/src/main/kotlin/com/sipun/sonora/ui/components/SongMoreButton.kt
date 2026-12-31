@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.sipun.sonora.ui.components

import android.app.Activity
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import com.sipun.sonora.ui.theme.ConcentricPillButton
import com.sipun.sonora.ui.theme.PillVariant
import com.sipun.sonora.ui.theme.SonoraHostedGlassDialog
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sipun.sonora.R
import com.sipun.sonora.data.media.AudioMetadataEditor
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.domain.Song
import com.sipun.sonora.feature.nowplaying.formatPlaybackTime
import com.sipun.sonora.player.PlayerController
import com.sipun.sonora.ui.theme.LocalGlassOverlayHost
import com.sipun.sonora.ui.theme.SonoraFloatingGlassMenu
import com.sipun.sonora.ui.theme.SonoraMenuItem
import com.sipun.sonora.ui.theme.SonoraMenuQuickAction
import com.sipun.sonora.ui.theme.accentGradientTint
import kotlinx.coroutines.launch

@Composable
fun SongMoreButton(
    song: Song,
    preferences: SonoraPreferences,
    modifier: Modifier = Modifier,
    playerController: PlayerController? = null,
    actions: SongActionConfig = SongActionConfig(),
    onOpenAlbum: ((String) -> Unit)? = null,
    onOpenArtist: ((String) -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onChanged: () -> Unit = {},
) {
    var showMore by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf<Rect?>(null) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showEditMetadata by remember { mutableStateOf(false) }
    var showRemoveConfirmation by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val deleteRequestLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            playerController?.removeSongById(song.id)
            onChanged()
        }
    }
    val favoriteIds by preferences.favoriteIdsFlow.collectAsStateWithLifecycle()
    val isFavorite = song.id in favoriteIds
    val overlayHost = LocalGlassOverlayHost.current
    val quickQueueLabel = stringResource(R.string.action_quick_queue)
    val quickFavoriteLabel = stringResource(R.string.action_quick_favorite)
    val quickPlaylistLabel = stringResource(R.string.action_quick_playlist)
    val playNextLabel = stringResource(R.string.play_next)
    val addToQueueLabel = stringResource(R.string.add_to_queue)
    val addToPlaylistLabel = stringResource(R.string.add_to_playlist)
    val removeFromPlaylistLabel = stringResource(R.string.remove_from_playlist)
    val openAlbumLabel = stringResource(R.string.open_album)
    val openArtistLabel = stringResource(R.string.open_artist)
    val editMetadataLabel = stringResource(R.string.edit_metadata)
    val songInfoLabel = stringResource(R.string.song_info)
    val removeFromLibraryLabel = stringResource(R.string.remove_from_library)

    val quickActions = buildList {
        if (actions.showAddToQueue && playerController != null) {
            add(
                SonoraMenuQuickAction(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    label = quickQueueLabel,
                    onClick = { playerController.addToQueue(song) },
                ),
            )
        }
        if (actions.showFavorite) {
            add(
                SonoraMenuQuickAction(
                    icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    label = quickFavoriteLabel,
                    active = isFavorite,
                    favoriteLottie = true,
                    onClick = {
                        preferences.toggleFavorite(song.id)
                        onChanged()
                    },
                ),
            )
        }
        if (actions.showPlaylist) {
            add(
                SonoraMenuQuickAction(
                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                    label = quickPlaylistLabel,
                    onClick = { showPlaylistDialog = true },
                ),
            )
        }
    }

    val menuItems = buildList {
        if (actions.showPlayNext && playerController != null) {
            add(
                SonoraMenuItem(
                    icon = Icons.Default.PlayArrow,
                    label = playNextLabel,
                    onClick = { playerController.playNext(song) },
                ),
            )
        }
        if (actions.showAddToQueue && playerController != null) {
            add(
                SonoraMenuItem(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    label = addToQueueLabel,
                    onClick = { playerController.addToQueue(song) },
                ),
            )
        }
        if (actions.showPlaylist) {
            add(
                SonoraMenuItem(
                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                    label = addToPlaylistLabel,
                    onClick = { showPlaylistDialog = true },
                ),
            )
        }
        if (actions.showRemoveFromPlaylist) {
            add(
                SonoraMenuItem(
                    icon = Icons.Default.RemoveCircleOutline,
                    label = removeFromPlaylistLabel,
                    dividerAbove = true,
                    onClick = { onRemoveFromPlaylist?.invoke() },
                ),
            )
        }
        if (actions.showAlbum && onOpenAlbum != null) {
            add(
                SonoraMenuItem(
                    icon = Icons.Default.Album,
                    label = openAlbumLabel,
                    subtitle = song.album,
                    dividerAbove = true,
                    onClick = { onOpenAlbum(song.album) },
                ),
            )
        }
        if (actions.showArtist && onOpenArtist != null) {
            add(
                SonoraMenuItem(
                    icon = Icons.Default.Person,
                    label = openArtistLabel,
                    subtitle = song.artist,
                    onClick = { onOpenArtist(song.artist) },
                ),
            )
        }
        if (actions.showEditMetadata) {
            add(
                SonoraMenuItem(
                    icon = Icons.Default.Edit,
                    label = editMetadataLabel,
                    onClick = { showEditMetadata = true },
                ),
            )
        }
        if (actions.showInfo) {
            add(
                SonoraMenuItem(
                    icon = Icons.Default.Info,
                    label = songInfoLabel,
                    onClick = { showInfoDialog = true },
                ),
            )
        }
        if (actions.showRemoveFromDevice) {
            add(
                SonoraMenuItem(
                    icon = Icons.Default.Delete,
                    label = removeFromLibraryLabel,
                    destructive = true,
                    dividerAbove = true,
                    onClick = { showRemoveConfirmation = true },
                ),
            )
        }
    }

    val overlayOwner = remember { Any() }
    val currentQuickActions by rememberUpdatedState(quickActions)
    val currentMenuItems by rememberUpdatedState(menuItems)
    val currentAnchorBounds by rememberUpdatedState(anchorBounds)

    LaunchedEffect(showMore, overlayHost) {
        if (overlayHost != null) {
            if (showMore) {
                overlayHost.show(overlayOwner) {
                    SonoraFloatingGlassMenu(
                        quickActions = currentQuickActions,
                        items = currentMenuItems,
                        onDismiss = {
                            showMore = false
                            overlayHost.clear(overlayOwner)
                        },
                        anchorRect = currentAnchorBounds,
                    )
                }
            } else {
                overlayHost.clear(overlayOwner)
            }
        }
    }

    DisposableEffect(overlayHost) {
        onDispose {
            overlayHost?.clear(overlayOwner)
        }
    }

    IconButton(
        onClick = { showMore = true },
        modifier = modifier.onGloballyPositioned { anchorBounds = it.boundsInRoot() },
    ) {
        Icon(
            Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.more_options),
            modifier = Modifier.accentGradientTint()
        )
    }

    if (showMore && overlayHost == null) {
        SonoraFloatingGlassMenu(
            quickActions = quickActions,
            items = menuItems,
            onDismiss = { showMore = false },
            anchorRect = anchorBounds,
        )
    }

    if (showPlaylistDialog) {
        AddToPlaylistDialog(song.id, preferences) {
            showPlaylistDialog = false
            onChanged()
        }
    }

    if (showRemoveConfirmation) {
        SonoraHostedGlassDialog(onDismiss = { showRemoveConfirmation = false }) {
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
                    ConcentricPillButton(
                        onClick = { showRemoveConfirmation = false },
                        variant = PillVariant.Neutral,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    ConcentricPillButton(
                        onClick = {
                            showRemoveConfirmation = false
                            scope.launch {
                                val uri = song.uri.toUri()
                                val deleteRequest =
                                    AudioMetadataEditor.getDeleteRequestIntentSender(context, uri)
                                if (deleteRequest != null) {
                                    deleteRequestLauncher.launch(
                                        IntentSenderRequest.Builder(deleteRequest).build()
                                    )
                                    return@launch
                                }
                                if (AudioMetadataEditor.delete(context, uri)) {
                                    playerController?.removeSongById(song.id)
                                    onChanged()
                                }
                            }
                        },
                        variant = PillVariant.Primary,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.action_remove))
                    }
                }
            }
        }
    }

    if (showEditMetadata) {
        MetadataEditorDialog(
            song = song,
            onDismiss = { showEditMetadata = false },
            onSaved = { updatedSong ->
                showEditMetadata = false
                if (playerController?.state?.value?.currentSong?.id == updatedSong.id) {
                    playerController.updateCurrentSong(updatedSong)
                }
                onChanged()
            },
        )
    }

    if (showInfoDialog) {
        SonoraHostedGlassDialog(onDismiss = { showInfoDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    stringResource(R.string.song_info),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(song.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(song.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(song.album, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (song.durationMs > 0L) {
                    Text(
                        formatPlaybackTime(song.durationMs),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                song.folder?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                ConcentricPillButton(
                    onClick = { showInfoDialog = false },
                    variant = PillVariant.Tonal,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.action_close))
                }
            }
        }
    }
}

package com.sipun.sonora.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sipun.sonora.R
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.ui.theme.ConcentricPillButton
import com.sipun.sonora.ui.theme.PillVariant
import com.sipun.sonora.ui.theme.SonoraHostedGlassDialog
import com.sipun.sonora.ui.theme.accentGradientTint

@Composable
fun AddToPlaylistDialog(songId: Long, preferences: SonoraPreferences, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val playlistExistsMessage = stringResource(R.string.playlist_exists)
    val playlists by preferences.playlistsFlow.collectAsStateWithLifecycle()
    var showCreate by rememberSaveable { mutableStateOf(false) }
    if (!showCreate) {
        SonoraHostedGlassDialog(onDismiss = onDismiss) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
            ) {
                Text(
                    stringResource(R.string.add_to_playlist),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (playlists.isEmpty()) {
                        Text(
                            stringResource(R.string.create_playlist_to_save),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LazyColumn(
                            Modifier.heightIn(max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(playlists, key = { it.id }) { playlist ->
                                val added = songId in playlist.songIds
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    supportingContent = {
                                        Text(
                                            if (added) {
                                                stringResource(R.string.already_added)
                                            } else {
                                                pluralStringResource(
                                                    R.plurals.song_count,
                                                    playlist.songIds.size,
                                                    playlist.songIds.size,
                                                )
                                            }
                                        )
                                    },
                                    leadingContent = {
                                        Icon(
                                            Icons.Default.LibraryMusic,
                                            null,
                                            tint = if (added) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.accentGradientTint()
                                        )
                                    },
                                    trailingContent = {
                                        if (added) Text(
                                            stringResource(R.string.added),
                                            color = MaterialTheme.colorScheme.primary,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        else IconButton(onClick = {
                                            preferences.addToPlaylist(playlist.id, songId)
                                        }) {
                                            Icon(
                                                Icons.Default.Add,
                                                stringResource(
                                                    R.string.action_add_to_playlist,
                                                    playlist.name
                                                ), modifier = Modifier.accentGradientTint()
                                            )
                                        }
                                    },
                                ) {
                                    Text(playlist.name)
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = { showCreate = true },
                        modifier = Modifier.padding(top = 6.dp)
                    ) { Text(stringResource(R.string.action_create_new_playlist)) }
                }
                Spacer(Modifier.height(10.dp))
                ConcentricPillButton(
                    onClick = onDismiss,
                    variant = PillVariant.Tonal,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.action_done))
                }
            }
        }
    } else {
        var name by rememberSaveable { mutableStateOf("") }
        SonoraHostedGlassDialog(onDismiss = { showCreate = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.new_playlist),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.playlist_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ConcentricPillButton(
                        onClick = { showCreate = false },
                        variant = PillVariant.Neutral,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    ConcentricPillButton(
                        onClick = {
                            val created = preferences.createPlaylist(name)
                            if (created == null) {
                                android.widget.Toast.makeText(
                                    context,
                                    playlistExistsMessage,
                                    android.widget.Toast.LENGTH_SHORT,
                                ).show()
                            } else {
                                preferences.addToPlaylist(created.id, songId)
                                showCreate = false
                            }
                        },
                        enabled = name.isNotBlank(),
                        variant = PillVariant.Primary,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.action_create))
                    }
                }
            }
        }
    }
}

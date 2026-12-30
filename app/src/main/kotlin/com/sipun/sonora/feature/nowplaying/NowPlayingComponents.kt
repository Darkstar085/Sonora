@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.sipun.sonora.feature.nowplaying

import android.content.ContentValues
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.core.net.toUri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.sipun.sonora.ui.theme.ConcentricPillButton
import com.sipun.sonora.ui.theme.PillVariant
import com.sipun.sonora.ui.theme.SonoraGlassBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sipun.sonora.R
import com.sipun.sonora.domain.Song
import com.sipun.sonora.ui.theme.accentGradientTint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


@Composable
internal fun QuickAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier.width(68.dp),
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
                    Icon(
                        icon,
                        contentDescription = label,
                        modifier = Modifier
                            .size(24.dp)
                            .accentGradientTint(),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
internal fun MoreOptionsSheet(
    playbackSpeed: Float = 1f,
    sleepTimerRemainingMs: Long? = null,
    onDismiss: () -> Unit,
    onAlbum: () -> Unit,
    onArtist: () -> Unit,
    onPlaylist: () -> Unit,
    onRingtone: () -> Unit,
    onSleepTimer: () -> Unit,
    onSpeed: () -> Unit,
    onEqualizer: () -> Unit,
    onEditMetadata: () -> Unit,
    onInfo: () -> Unit,
    onRemove: () -> Unit,
) {
    SonoraGlassBottomSheet(onDismiss = onDismiss) {
        Text(
            stringResource(R.string.more_options),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            MoreOption(Icons.Default.Album, stringResource(R.string.action_go_to_album), onClick = onAlbum)
            MoreOption(Icons.Default.Person, stringResource(R.string.action_go_to_artist), onClick = onArtist)
            MoreOption(
                Icons.AutoMirrored.Filled.PlaylistAdd,
                stringResource(R.string.add_to_playlist),
                onClick = onPlaylist
            )
            MoreOption(
                Icons.Default.Notifications,
                stringResource(R.string.action_set_as_ringtone),
                onClick = onRingtone,
            )
            MoreOption(
                Icons.Default.Timer,
                if (sleepTimerRemainingMs != null) {
                    stringResource(
                        R.string.sleep_timer_active,
                        formatPlaybackTime(sleepTimerRemainingMs),
                    )
                } else {
                    stringResource(R.string.sleep_timer_title)
                },
                onClick = onSleepTimer,
            )
            MoreOption(
                Icons.Default.Speed,
                if (playbackSpeed != 1f) {
                    stringResource(R.string.playback_speed_active, speedLabel(playbackSpeed))
                } else {
                    stringResource(R.string.playback_speed_title)
                },
                onClick = onSpeed,
            )
            MoreOption(Icons.Default.Equalizer, stringResource(R.string.equalizer_title), onClick = onEqualizer)
            MoreOption(Icons.Default.Edit, stringResource(R.string.edit_metadata), onClick = onEditMetadata)
            MoreOption(Icons.Default.Info, stringResource(R.string.action_show_song_info), onClick = onInfo)
            MoreOption(
                Icons.Default.DeleteOutline,
                stringResource(R.string.remove_from_library),
                onClick = onRemove,
                destructive = true
            )
        }
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.75.dp)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
        )
        Spacer(Modifier.height(12.dp))
        ConcentricPillButton(
            onClick = onDismiss,
            variant = PillVariant.Tonal,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                stringResource(R.string.action_close),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun MoreOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
    val color = if (destructive) MaterialTheme.colorScheme.error else LocalContentColor.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            null,
            tint = color,
            modifier = Modifier
                .size(24.dp)
                .then(if (destructive) Modifier else Modifier.accentGradientTint()),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = color,
        )
    }
}

@Composable
internal fun QueueDialog(
    queue: List<Song>,
    currentIndex: Int,
    onSelect: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(28.dp),
            color = dialogSurfaceColor(),
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
        ) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.queue_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 14.dp),
                )

                if (queue.isEmpty()) {
                    Text(
                        stringResource(R.string.queue_unavailable),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val listState = rememberLazyListState()
                    LaunchedEffect(queue, currentIndex) {
                        if (queue.isNotEmpty() && currentIndex in queue.indices) {
                            listState.scrollToItem((currentIndex - 4).coerceAtLeast(0))
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 480.dp)
                            .padding(horizontal = 12.dp),
                    ) {
                        itemsIndexed(
                            queue,
                            key = { index, song -> "${song.id}_$index" }) { index, song ->
                            val isCurrent = index == currentIndex
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        if (isCurrent) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .clickable { onSelect(index) }
                                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.width(36.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (isCurrent) {
                                            Icon(
                                                Icons.Default.GraphicEq,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .accentGradientTint(),
                                            )
                                        } else {
                                            Text(
                                                (index + 1).toString(),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            song.title,
                                            color = MaterialTheme.colorScheme.primary,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            song.artist,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    IconButton(
                                        onClick = { onRemove(index) },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = stringResource(R.string.action_remove_from_queue),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                    horizontalArrangement = if (queue.isNotEmpty()) Arrangement.SpaceBetween else Arrangement.End,
                ) {
                    if (queue.isNotEmpty()) {
                        TextButton(onClick = onClear) {
                            Text(
                                stringResource(R.string.action_clear_queue),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            }
        }
    }
}

@Composable
internal fun SongInfoDialog(song: Song, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(28.dp),
            color = dialogSurfaceColor(),
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                DialogTitle(stringResource(R.string.song_info))
                Spacer(Modifier.height(20.dp))
                SongInfoItem(stringResource(R.string.metadata_title), song.title)
                SongInfoItem(stringResource(R.string.metadata_artist), song.artist)
                SongInfoItem(stringResource(R.string.metadata_album), song.album)
                song.genre?.let { SongInfoItem(stringResource(R.string.metadata_genre), it) }
                song.year?.let { SongInfoItem(stringResource(R.string.metadata_year), it.toString()) }
                song.trackNumber?.let { SongInfoItem(stringResource(R.string.metadata_track), it.toString()) }
                song.folder?.let { SongInfoItem(stringResource(R.string.metadata_folder), it) }
                DialogCloseButton(onDismiss)
            }
        }
    }
}

@Composable
private fun SongInfoItem(label: String, value: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun dialogSurfaceColor(): Color {
    return if (MaterialTheme.colorScheme.background.luminance() > 0.5f) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
}

@Composable
private fun DialogTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DialogCloseButton(onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalArrangement = Arrangement.End,
    ) {
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
    }
}

@Composable
internal fun PlaybackSpeedDialog(
    currentSpeed: Float,
    onSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(28.dp),
            color = dialogSurfaceColor(),
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                DialogTitle(stringResource(R.string.playback_speed_title))
                Spacer(Modifier.height(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    speeds.chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            row.forEach { speed ->
                                val selected = speed == currentSpeed
                                DialogOption(
                                    text = speedLabel(speed),
                                    selected = selected,
                                    onClick = { onSelect(speed) },
                                )
                            }
                        }
                    }
                }
                DialogCloseButton(onDismiss)
            }
        }
    }
}

@Composable
internal fun SleepTimerDialog(
    remainingMs: Long? = null,
    onSelect: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = listOf(15, 30, 45, 60)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(28.dp),
            color = dialogSurfaceColor(),
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                DialogTitle(stringResource(R.string.sleep_timer_title))
                if (remainingMs != null) {
                    Text(
                        stringResource(R.string.sleep_timer_stops_in, formatPlaybackTime(remainingMs)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    options.chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            row.forEach { minutes ->
                                DialogOption(
                                    text = stringResource(R.string.sleep_timer_minutes, minutes),
                                    onClick = { onSelect(minutes) },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                        .clickable { onSelect(null) }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.sleep_timer_cancel),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                DialogCloseButton(onDismiss)
            }
        }
    }
}

@Composable
private fun RowScope.DialogOption(
    text: String,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                }
            )
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun speedLabel(speed: Float): String = stringResource(
    R.string.playback_speed_value,
    if (speed == 1f) "1" else speed.toString(),
)

internal fun setAsRingtone(context: android.content.Context, song: Song) {
    val appContext = context.applicationContext
    if (!Settings.System.canWrite(appContext)) {
        context.startActivity(
            Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                "package:${appContext.packageName}".toUri(),
            ),
        )
        Toast.makeText(
            appContext,
            appContext.getString(R.string.ringtone_permission_required),
            Toast.LENGTH_LONG
        ).show()
        return
    }

    kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
        runCatching {
            val resolver = appContext.contentResolver
            val source = song.uri.toUri()
            val mimeType = resolver.getType(source)?.takeIf { it.startsWith("audio/") } ?: "audio/mpeg"
            val extension = android.webkit.MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(mimeType)
                ?.takeIf { it.isNotBlank() }
                ?: "mp3"
            val safeTitle = song.title
                .replace(Regex("""[\\/:*?"<>|]"""), "_")
                .trim()
                .ifBlank { "track_${song.id}" }
            val displayName = "Sonora_$safeTitle.$extension"
            val collection =
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val existing = resolver.query(
                collection,
                arrayOf(MediaStore.Audio.Media._ID),
                "${MediaStore.Audio.Media.DISPLAY_NAME} = ? AND ${MediaStore.Audio.Media.RELATIVE_PATH} = ?",
                arrayOf(displayName, "Ringtones/"),
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    android.content.ContentUris.withAppendedId(collection, cursor.getLong(0))
                } else null
            }
            val uri = existing ?: run {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "Ringtones/")
                    put(MediaStore.Audio.Media.IS_RINGTONE, 1)
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
                val created = resolver.insert(collection, values) ?: error("Unable to create ringtone")
                resolver.openInputStream(source).use { input ->
                    resolver.openOutputStream(created).use { output ->
                        requireNotNull(input)
                        requireNotNull(output)
                        input.copyTo(output)
                    }
                }
                resolver.update(
                    created,
                    ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) },
                    null,
                    null
                )
                created
            }
            withContext(Dispatchers.Main) {
                RingtoneManager.setActualDefaultRingtoneUri(
                    appContext,
                    RingtoneManager.TYPE_RINGTONE,
                    uri
                )
                Toast.makeText(
                    appContext,
                    appContext.getString(R.string.ringtone_set_success),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }.onFailure {
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    appContext,
                    appContext.getString(R.string.ringtone_set_failed),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
}

internal fun openEqualizer(context: android.content.Context) {
    val intent = Intent(android.media.audiofx.AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL)
    if (intent.resolveActivity(context.packageManager) != null) {
        context.startActivity(intent)
    } else {
        context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS))
    }
}


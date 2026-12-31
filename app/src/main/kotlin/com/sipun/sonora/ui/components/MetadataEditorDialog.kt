package com.sipun.sonora.ui.components

import android.app.Activity
import android.net.Uri
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.font.FontWeight
import com.sipun.sonora.ui.theme.ConcentricPillButton
import com.sipun.sonora.ui.theme.PillVariant
import com.sipun.sonora.ui.theme.SonoraHostedGlassDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.sipun.sonora.R
import com.sipun.sonora.data.media.AndroidMusicRepository
import com.sipun.sonora.data.media.AudioMetadataEditor
import com.sipun.sonora.data.media.EditableSongMetadata
import com.sipun.sonora.domain.Song
import com.sipun.sonora.ui.theme.accentGradientTint

@Composable
fun MetadataEditorDialog(song: Song, onDismiss: () -> Unit, onSaved: (Song) -> Unit) {
    val context = LocalContext.current
    var metadataLoaded by rememberSaveable(song.id) { mutableStateOf(false) }
    var title by rememberSaveable(song.id) { mutableStateOf(song.title) }
    var artist by rememberSaveable(song.id) { mutableStateOf(song.artist) }
    var album by rememberSaveable(song.id) { mutableStateOf(song.album) }
    var albumArtist by rememberSaveable(song.id) { mutableStateOf("") }
    var genre by rememberSaveable(song.id) { mutableStateOf(song.genre.orEmpty()) }
    var year by rememberSaveable(song.id) { mutableStateOf(song.year?.toString().orEmpty()) }
    var track by rememberSaveable(song.id) {
        mutableStateOf(
            song.trackNumber?.toString().orEmpty()
        )
    }
    var disc by rememberSaveable(song.id) { mutableStateOf("") }
    var composer by rememberSaveable(song.id) { mutableStateOf("") }
    var comment by rememberSaveable(song.id) { mutableStateOf("") }
    var grouping by rememberSaveable(song.id) { mutableStateOf("") }
    var lyrics by rememberSaveable(song.id) { mutableStateOf("") }
    var copyright by rememberSaveable(song.id) { mutableStateOf("") }
    var bpm by rememberSaveable(song.id) { mutableStateOf("") }
    var activeArtworkSlot by rememberSaveable(song.id) {
        mutableIntStateOf(com.sipun.sonora.data.media.AudioTechnicalInfo.PICTURE_TYPE_FRONT)
    }
    var artworkSlots by remember(song.id) {
        mutableStateOf<Map<Int, com.sipun.sonora.data.media.ArtworkSlotInfo>>(emptyMap())
    }
    var artworkUpdates by remember(song.id) { mutableStateOf<Map<Int, Uri?>>(emptyMap()) }
    var saving by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(!metadataLoaded) }
    var error by remember { mutableStateOf<String?>(null) }
    var fallbackErrorClassName by remember { mutableStateOf<String?>(null) }
    var saveRequest by remember { mutableIntStateOf(0) }

    LaunchedEffect(song.id) {
        if (!metadataLoaded || (artworkUpdates.isEmpty() && artworkSlots.isEmpty())) {
            runCatching { AudioMetadataEditor.read(context, song) }
                .onSuccess { metadata ->
                    if (!metadataLoaded) {
                        title = metadata.title
                        artist = metadata.artist
                        album = metadata.album
                        albumArtist = metadata.albumArtist
                        genre = metadata.genre
                        year = metadata.year?.toString().orEmpty()
                        track = metadata.track?.toString().orEmpty()
                        disc = metadata.disc?.toString().orEmpty()
                        composer = metadata.composer
                        comment = metadata.comment
                        grouping = metadata.grouping
                        lyrics = metadata.lyrics
                        copyright = metadata.copyright
                        bpm = metadata.bpm?.toString().orEmpty()
                        metadataLoaded = true
                    }
                    if (artworkUpdates.isEmpty()) {
                        artworkSlots = metadata.artworkSlots
                    }
                }
        }
        loading = false
    }

    val writeAccessLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            saveRequest++
        } else {
            saving = false
        }
    }

    val mediaManagementLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        val sender = AudioMetadataEditor.getWriteRequestIntentSender(
            context,
            song.uri.toUri(),
        )
        if (sender != null) {
            writeAccessLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } else {
            saveRequest++
        }
    }

    val noWriteAccessMessage = stringResource(R.string.metadata_error_no_write_access)
    val unknownErrorMessage = stringResource(R.string.metadata_error_unknown)

    LaunchedEffect(saveRequest) {
        if (saveRequest == 0) return@LaunchedEffect
        val frontChanged = com.sipun.sonora.data.media.AudioTechnicalInfo.PICTURE_TYPE_FRONT in artworkUpdates
        val result = runCatching {
            AudioMetadataEditor.save(
                context,
                song,
                EditableSongMetadata(
                    title, artist, album, albumArtist, genre,
                    year.toIntOrNull(), track.toIntOrNull(), disc.toIntOrNull(),
                    composer, comment, grouping, lyrics, copyright, bpm.toIntOrNull(),
                ),
                artworkUri = null,
                artworkChanged = frontChanged,
                artworkUpdates = artworkUpdates,
            )
        }
        saving = false
        result.onSuccess {
            onSaved(
                song.copy(
                    title = title,
                    artist = artist,
                    album = album,
                    genre = genre.ifBlank { null },
                    year = year.toIntOrNull(),
                    trackNumber = track.toIntOrNull(),
                    albumArtUri = if (frontChanged) null else song.albumArtUri,
                )
            )
            AndroidMusicRepository.notifyMetadataChanged()
        }.onFailure {
            if (it is com.sipun.sonora.data.media.MediaWriteAccessRequiredException) {
                val sender = AudioMetadataEditor.getWriteRequestIntentSender(
                    context,
                    song.uri.toUri()
                )
                if (sender != null) {
                    saving = true
                    writeAccessLauncher.launch(IntentSenderRequest.Builder(sender).build())
                } else {
                    error = noWriteAccessMessage
                    fallbackErrorClassName = null
                }
            } else {
                val cause = it.cause
                val resolvedMessage = it.message ?: cause?.message
                if (resolvedMessage != null) {
                    error = resolvedMessage
                    fallbackErrorClassName = null
                } else {
                    error = null
                    fallbackErrorClassName = it::class.simpleName ?: unknownErrorMessage
                }
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            artworkUpdates = artworkUpdates + (activeArtworkSlot to uri)
        }
    }

    val errorMessage = error ?: fallbackErrorClassName?.let {
        stringResource(R.string.metadata_error_saving_prefix, it)
    }
    if (errorMessage != null) {
        SonoraHostedGlassDialog(
            onDismiss = {
                error = null
                fallbackErrorClassName = null
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.metadata_save_failed, "").trimEnd(':', ' '),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ConcentricPillButton(
                    onClick = {
                        error = null
                        fallbackErrorClassName = null
                    },
                    variant = PillVariant.Tonal,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.action_ok))
                }
            }
        }
    } else {
        SonoraHostedGlassDialog(
            onDismiss = { if (!saving) onDismiss() },
            dismissOnBackdropClick = !saving,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.edit_metadata),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        val slotLabels = mapOf(
                            com.sipun.sonora.data.media.AudioTechnicalInfo.PICTURE_TYPE_FRONT to stringResource(R.string.artwork_slot_front),
                            com.sipun.sonora.data.media.AudioTechnicalInfo.PICTURE_TYPE_BACK to stringResource(R.string.artwork_slot_back),
                            com.sipun.sonora.data.media.AudioTechnicalInfo.PICTURE_TYPE_DISC to stringResource(R.string.artwork_slot_disc),
                            com.sipun.sonora.data.media.AudioTechnicalInfo.PICTURE_TYPE_ARTIST to stringResource(R.string.artwork_slot_artist),
                        )
                        fun slotPreview(type: Int): Any? =
                            if (type in artworkUpdates) artworkUpdates[type] else artworkSlots[type]?.data

                        val activePreview = slotPreview(activeArtworkSlot)
                        val activeInfo = if (activeArtworkSlot in artworkUpdates) null else artworkSlots[activeArtworkSlot]
                        val filledCount = com.sipun.sonora.data.media.AudioTechnicalInfo.supportedArtworkTypes.count { slotPreview(it) != null }
                        val slotShape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.metadata_artwork),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "$filledCount / 4 slots",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(slotShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (activePreview != null) {
                                        AsyncImage(
                                            model = activePreview,
                                            contentDescription = slotLabels[activeArtworkSlot],
                                            modifier = Modifier.size(84.dp),
                                            contentScale = ContentScale.Crop,
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.Album,
                                            null,
                                            modifier = Modifier
                                                .size(52.dp)
                                                .accentGradientTint(),
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.padding(start = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    val infoText = if (activeInfo != null) {
                                        val dims = if (activeInfo.width > 0 && activeInfo.height > 0) "${activeInfo.width}×${activeInfo.height} • " else ""
                                        dims + com.sipun.sonora.data.media.AudioTechnicalInfo.formatFileSize(activeInfo.sizeBytes.toLong())
                                    } else if (activePreview != null) {
                                        slotLabels[activeArtworkSlot].orEmpty()
                                    } else {
                                        stringResource(R.string.artwork_slot_empty)
                                    }
                                    Text(
                                        infoText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Button(onClick = { picker.launch("image/*") }) {
                                        Icon(Icons.Default.Edit, null)
                                        Text(
                                            if (activePreview == null) stringResource(R.string.metadata_add_artwork)
                                            else stringResource(R.string.artwork_replace_image),
                                            modifier = Modifier.padding(start = 6.dp),
                                        )
                                    }
                                    if (activePreview != null) {
                                        TextButton(onClick = {
                                            artworkUpdates = artworkUpdates + (activeArtworkSlot to null)
                                        }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                null,
                                                modifier = Modifier.accentGradientTint(),
                                            )
                                            Text(stringResource(R.string.metadata_remove_artwork))
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                com.sipun.sonora.data.media.AudioTechnicalInfo.supportedArtworkTypes.forEach { slotType ->
                                    val thumb = slotPreview(slotType)
                                    val selected = slotType == activeArtworkSlot
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .clip(slotShape)
                                                .background(
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                                                    slotShape,
                                                )
                                                .border(
                                                    width = if (selected) 2.dp else 0.75.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                                    shape = slotShape,
                                                )
                                                .clickable { activeArtworkSlot = slotType },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (thumb != null) {
                                                AsyncImage(
                                                    model = thumb,
                                                    contentDescription = slotLabels[slotType],
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop,
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Default.Album,
                                                    null,
                                                    modifier = Modifier.size(20.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                                )
                                            }
                                        }
                                        Text(
                                            text = slotLabels[slotType].orEmpty(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    fun field(
                        label: Int,
                        value: String,
                        update: (String) -> Unit,
                        singleLine: Boolean = true
                    ) {
                        item {
                            OutlinedTextField(
                                value = value,
                                onValueChange = update,
                                label = { Text(stringResource(label)) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = singleLine,
                            )
                        }
                    }

                    field(R.string.metadata_title, title, { title = it })
                    field(R.string.metadata_artist, artist, { artist = it })
                    field(R.string.metadata_album, album, { album = it })
                    field(R.string.metadata_album_artist, albumArtist, { albumArtist = it })
                    field(R.string.metadata_genre, genre, { genre = it })
                    field(R.string.metadata_year, year, { year = it.filter(Char::isDigit).take(4) })
                    field(R.string.metadata_track, track, { track = it.filter(Char::isDigit).take(3) })
                    field(R.string.metadata_disc, disc, { disc = it.filter(Char::isDigit).take(3) })
                    field(R.string.metadata_composer, composer, { composer = it })
                    field(R.string.metadata_grouping, grouping, { grouping = it })
                    field(R.string.metadata_copyright, copyright, { copyright = it })
                    field(R.string.metadata_bpm, bpm, { bpm = it.filter(Char::isDigit).take(4) })
                    field(R.string.metadata_comment, comment, { comment = it }, false)
                    field(R.string.metadata_lyrics, lyrics, { lyrics = it }, false)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ConcentricPillButton(
                        onClick = onDismiss,
                        enabled = !saving,
                        variant = PillVariant.Neutral,
                        modifier = Modifier.weight(0.9f),
                    ) {
                        Text(stringResource(R.string.action_cancel), maxLines = 1, softWrap = false)
                    }
                    ConcentricPillButton(
                        onClick = {
                            saving = true
                            val sender = AudioMetadataEditor.getWriteRequestIntentSender(
                                context,
                                song.uri.toUri(),
                            )
                            if (sender != null) {
                                writeAccessLauncher.launch(
                                    IntentSenderRequest.Builder(sender).build(),
                                )
                            } else {
                                saveRequest++
                            }
                        },
                        enabled = !saving && !loading && title.isNotBlank(),
                        variant = PillVariant.Primary,
                        modifier = Modifier.weight(1.25f),
                    ) {
                        if (saving) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                        else Text(stringResource(R.string.metadata_save), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

package com.sipun.sonora.player

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.sipun.sonora.R
import com.sipun.sonora.data.media.AndroidMusicRepository
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.domain.Song
import com.sipun.sonora.widget.SonoraWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlayerController(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = SonoraPreferences(appContext)
    private val musicRepository = AndroidMusicRepository(appContext)
    private val artworkLoader = ArtworkLoader(appContext)
    private val artworkScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var artworkJob: Job? = null
    private var playExternalJob: Job? = null
    private var positionUpdateJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var widgetUpdateJob: Job? = null
    private var lastPersistedElapsedMs = 0L
    private var lastPersistedKey: String? = null
    private var lastWidgetUpdateElapsedMs = 0L
    private var lastWidgetKey: String? = null
    private val _state = MutableStateFlow(
        PlayerState(playbackSpeed = preferences.playbackSpeed()),
    )
    val state: StateFlow<PlayerState> = _state.asStateFlow()
    private var controller: MediaController? = null
    private var pendingQueue: Triple<List<Song>, Int, Long>? = null
    private var pendingQueueShuffled = false
    private var pendingExternalUri: Uri? = null
    private var restoredLastPlayed = false
    private val controllerFuture = MediaController.Builder(
        appContext,
        SessionToken(appContext, ComponentName(appContext, SonoraPlaybackService::class.java)),
    ).buildAsync()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = updateState()

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updateState()
            if (isPlaying) startPositionUpdates() else stopPositionUpdates()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            _state.value = _state.value.copy(artworkData = null)
            updateState()
            loadCurrentArtwork()
        }
    }

    init {
        controllerFuture.addListener(
            {
                runCatching { controllerFuture.get() }.onSuccess { mediaController ->
                    controller = mediaController
                    mediaController.addListener(listener)
                    val savedSpeed = preferences.playbackSpeed()
                    if (savedSpeed != 1f) {
                        mediaController.setPlaybackSpeed(savedSpeed)
                    }
                    restoreLastPlayedIfNeeded()
                    pendingQueue?.let { (songs, index, startPos) ->
                        pendingQueue = null
                        if (pendingQueueShuffled) {
                            pendingQueueShuffled = false
                            playQueueShuffled(songs)
                        } else {
                            playQueue(songs, index, startPos)
                        }
                    }
                    pendingExternalUri?.let { uri ->
                        pendingExternalUri = null
                        playExternal(uri)
                    }
                    updateState()
                    if (mediaController.isPlaying) startPositionUpdates()
                }
            },
            appContext.mainExecutor,
        )
    }

    fun playExternal(uri: Uri) {
        val mediaController = controller ?: run {
            pendingExternalUri = uri
            return
        }

        playExternalJob?.cancel()
        playExternalJob = artworkScope.launch {
            val metadata = withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(appContext, uri)
                    MediaMetadata.Builder()
                        .setTitle(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE))
                        .setArtist(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST))
                        .setAlbumTitle(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM))
                        .build()
                } catch (_: Exception) {
                    MediaMetadata.Builder().build()
                } finally {
                    retriever.release()
                }
            }

            val librarySongs = runCatching { musicRepository.songs() }.getOrDefault(emptyList())
            val queueIndex = librarySongs.indexOfFirst { it.uri == uri.toString() }
            if (queueIndex >= 0) {
                mediaController.setMediaItems(
                    librarySongs.map(::toMediaItem),
                    queueIndex,
                    C.TIME_UNSET,
                )
            } else {
                mediaController.setMediaItem(
                    MediaItem.Builder()
                        .setUri(uri)
                        .setMediaId("ext:$uri")
                        .setMediaMetadata(metadata)
                        .build(),
                )
            }
            mediaController.prepare()
            mediaController.play()
            loadCurrentArtwork()
            updateState(if (queueIndex >= 0) librarySongs else null)
        }
    }

    fun playQueue(songs: List<Song>, startIndex: Int = 0, startPositionMs: Long = C.TIME_UNSET) {
        if (songs.isEmpty()) return
        val mediaController = controller ?: run {
            pendingQueue = Triple(songs, startIndex, startPositionMs)
            return
        }
        val clampedPosition = if (startPositionMs == C.TIME_UNSET) {
            C.TIME_UNSET
        } else {
            startPositionMs.coerceAtLeast(0L)
        }
        mediaController.setMediaItems(
            songs.map(::toMediaItem),
            startIndex.coerceIn(0, songs.lastIndex),
            clampedPosition,
        )
        mediaController.prepare()
        mediaController.play()
        loadCurrentArtwork()
        updateState(songs)
    }

    fun playQueueShuffled(songs: List<Song>) {
        if (songs.isEmpty()) return
        val mediaController = controller ?: run {
            pendingQueue = Triple(songs, 0, C.TIME_UNSET)
            pendingQueueShuffled = true
            return
        }
        mediaController.setMediaItems(
            songs.map(::toMediaItem),
            songs.indices.random(),
            C.TIME_UNSET,
        )
        mediaController.shuffleModeEnabled = true
        mediaController.prepare()
        mediaController.play()
        loadCurrentArtwork()
        updateState(songs)
    }

    fun playNext(song: Song) {
        controller?.let { mediaController ->
            val wasEmpty = mediaController.mediaItemCount == 0
            val item = toMediaItem(song)
            val insertIndex = if (wasEmpty) 0 else (mediaController.currentMediaItemIndex + 1).coerceAtLeast(0)
            mediaController.addMediaItem(insertIndex, item)
            if (wasEmpty && mediaController.playbackState == Player.STATE_IDLE) {
                mediaController.prepare()
            }
            val currentQueue = _state.value.queue.toMutableList()
            currentQueue.add(insertIndex.coerceAtMost(currentQueue.size), song)
            updateState(currentQueue)
        }
    }

    fun addToQueue(song: Song) {
        controller?.let { mediaController ->
            val wasEmpty = mediaController.mediaItemCount == 0
            mediaController.addMediaItem(toMediaItem(song))
            if (wasEmpty && mediaController.playbackState == Player.STATE_IDLE) {
                mediaController.prepare()
            }
            updateState(_state.value.queue + song)
        }
    }

    fun removeFromQueue(index: Int) {
        val mediaController = controller ?: return
        if (index !in 0 until mediaController.mediaItemCount) return
        mediaController.removeMediaItem(index)
        val currentQueue = _state.value.queue.toMutableList()
        if (index in currentQueue.indices) {
            currentQueue.removeAt(index)
            updateState(currentQueue)
        } else {
            updateState()
        }
    }

    fun removeSongById(songId: Long) {
        val mediaController = controller ?: return
        val index = (0 until mediaController.mediaItemCount).firstOrNull {
            mediaController.getMediaItemAt(it).mediaId == songId.toString()
        }
        if (index != null) {
            removeFromQueue(index)
        }
        AndroidMusicRepository.notifyMetadataChanged()
    }

    fun clearQueue() {
        val mediaController = controller ?: return
        mediaController.clearMediaItems()
        mediaController.stop()
        preferences.clearLastPlayed()
        lastPersistedKey = null
        _state.value = _state.value.copy(
            currentSong = null,
            artworkData = null,
            isPlaying = false,
            positionMs = 0L,
            durationMs = 0L,
            queue = emptyList(),
            queueIndex = -1,
            hasPrevious = false,
            hasNext = false,
        )
        scheduleWidgetUpdate(force = true)
    }

    fun togglePlayPause() {
        controller?.let { mediaController ->
            if (mediaController.isPlaying) {
                mediaController.pause()
            } else if (mediaController.currentMediaItem != null) {
                if (mediaController.playbackState == Player.STATE_IDLE) {
                    mediaController.prepare()
                }
                mediaController.play()
            } else {
                preferences.lastPlayed()?.let { song ->
                    val position = if (preferences.resumePlayback()) {
                        preferences.lastPlayedPositionMs()
                    } else {
                        0L
                    }
                    playExternalJob?.cancel()
                    playExternalJob = artworkScope.launch {
                        if (mediaController.currentMediaItem != null) return@launch
                        setQueueStartingWithSong(mediaController, song, position)
                        mediaController.prepare()
                        mediaController.play()
                        loadCurrentArtwork()
                        updateState()
                    }
                }
            }
        }
        updateState()
    }

    fun pause() {
        controller?.pause()
        updateState()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        updateState()
    }

    fun skipNext() {
        controller?.takeIf { it.hasNextMediaItem() }?.seekToNextMediaItem()
        updateState()
    }

    fun skipPrevious() {
        controller?.let {
            if (it.currentPosition > 3_000L) it.seekTo(0L)
            else if (it.hasPreviousMediaItem()) it.seekToPreviousMediaItem()
        }
        updateState()
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
        updateState()
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        preferences.setPlaybackSpeed(clamped)
        controller?.setPlaybackSpeed(clamped)
        updateState()
    }

    fun startSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (minutes == null || minutes <= 0) {
            _state.value = _state.value.copy(sleepTimerRemainingMs = null)
            return
        }
        val endElapsed = SystemClock.elapsedRealtime() + minutes * 60_000L
        _state.value = _state.value.copy(sleepTimerRemainingMs = minutes * 60_000L)
        sleepTimerJob = artworkScope.launch {
            while (true) {
                val remaining = (endElapsed - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _state.value = _state.value.copy(sleepTimerRemainingMs = remaining)
                if (remaining == 0L) {
                    pause()
                    _state.value = _state.value.copy(sleepTimerRemainingMs = null)
                    break
                }
                delay(1_000L)
            }
        }
    }

    fun cancelSleepTimer() = startSleepTimer(null)

    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
        updateState()
    }

    fun refresh() {
        updateState()
    }

    fun updateCurrentSong(song: Song) {
        val mediaController = controller ?: return
        val index = mediaController.currentMediaItemIndex
        if (index !in 0 until mediaController.mediaItemCount) return
        val current = mediaController.getMediaItemAt(index)
        val metadata = current.mediaMetadata.buildUpon()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .setArtworkUri(song.albumArtUri?.let(Uri::parse))
            .build()
        _state.value = _state.value.copy(artworkData = null)
        mediaController.replaceMediaItem(
            index,
            current.buildUpon().setMediaMetadata(metadata).build(),
        )
        updateState(_state.value.queue.map { if (it.id == song.id) song else it })
        loadCurrentArtwork()
    }

    fun release() {
        artworkJob?.cancel()
        playExternalJob?.cancel()
        positionUpdateJob?.cancel()
        sleepTimerJob?.cancel()
        widgetUpdateJob?.cancel()
        artworkScope.cancel()
        controller?.removeListener(listener)
        MediaController.releaseFuture(controllerFuture)
    }

    private fun startPositionUpdates() {
        if (positionUpdateJob?.isActive == true) return

        positionUpdateJob = artworkScope.launch {
            while (true) {
                updatePlaybackPosition()
                delay(250L)
            }
        }
    }

    private fun stopPositionUpdates() {
        positionUpdateJob?.cancel()
        positionUpdateJob = null
    }

    private fun updatePlaybackPosition() {
        val mediaController = controller ?: return
        val duration = mediaController.duration
            .takeIf { it != C.TIME_UNSET }
            ?.coerceAtLeast(0L)
            ?: 0L
        val position = mediaController.currentPosition.coerceAtLeast(0L)
        val isPlaying = mediaController.isPlaying

        _state.value = _state.value.copy(
            isPlaying = isPlaying,
            positionMs = position,
            durationMs = duration,
        )

        val now = SystemClock.elapsedRealtime()
        val song = _state.value.currentSong ?: return

        if (now - lastPersistedElapsedMs >= POSITION_SAVE_INTERVAL_MS) {
            lastPersistedElapsedMs = now
            artworkScope.launch(Dispatchers.IO) {
                preferences.savePlaybackPosition(
                    songId = song.id,
                    positionMs = position,
                    durationMs = duration,
                    isPlaying = isPlaying,
                )
            }
        }

        if (now - lastWidgetUpdateElapsedMs >= WIDGET_UPDATE_INTERVAL_MS) {
            scheduleWidgetUpdate(force = false)
        }
    }

    private fun scheduleWidgetUpdate(force: Boolean) {
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastWidgetUpdateElapsedMs < WIDGET_UPDATE_INTERVAL_MS) return
        if (widgetUpdateJob?.isActive == true && !force) return
        lastWidgetUpdateElapsedMs = now
        widgetUpdateJob?.cancel()
        widgetUpdateJob = artworkScope.launch(Dispatchers.IO) {
            SonoraWidgetProvider.updateAllWidgets(appContext)
        }
    }

    private fun restoreLastPlayedIfNeeded() {
        if (restoredLastPlayed || !preferences.resumePlayback()) return
        val mediaController = controller ?: return
        if (mediaController.currentMediaItem != null) {
            restoredLastPlayed = true
            return
        }

        val song = preferences.lastPlayed() ?: return
        restoredLastPlayed = true
        playExternalJob?.cancel()
        playExternalJob = artworkScope.launch {
            if (mediaController.currentMediaItem != null) return@launch
            setQueueStartingWithSong(
                mediaController,
                song,
                preferences.lastPlayedPositionMs().coerceAtLeast(0L),
            )
            mediaController.prepare()
            loadCurrentArtwork()
        }
    }

    private suspend fun setQueueStartingWithSong(
        mediaController: MediaController,
        song: Song,
        positionMs: Long,
    ) {
        val librarySongs = runCatching { musicRepository.songs() }.getOrDefault(emptyList())
        val queueIndex = librarySongs.indexOfFirst { it.uri == song.uri }
            .takeIf { it >= 0 }
            ?: librarySongs.indexOfFirst { it.id == song.id }

        if (queueIndex >= 0) {
            mediaController.setMediaItems(
                librarySongs.map(::toMediaItem),
                queueIndex,
                positionMs.coerceAtLeast(0L),
            )
        } else {
            mediaController.setMediaItem(
                toMediaItem(song),
                positionMs.coerceAtLeast(0L),
            )
        }
    }

    private fun loadCurrentArtwork() {
        val mediaController = controller ?: return
        val item = mediaController.currentMediaItem ?: return
        if (item.mediaMetadata.artworkData != null) return

        artworkJob?.cancel()
        artworkJob = artworkScope.launch {
            val artwork = withContext(Dispatchers.IO) {
                artworkLoader.extractEmbeddedArtwork(item.localConfiguration?.uri)
                    ?: artworkLoader.loadArtwork(item.mediaMetadata.artworkUri)
            } ?: return@launch

            val currentIndex = mediaController.currentMediaItemIndex
            val current = mediaController.currentMediaItem ?: return@launch
            if (current.mediaId != item.mediaId || currentIndex !in 0 until mediaController.mediaItemCount) return@launch

            val metadata = current.mediaMetadata.buildUpon()
                .setArtworkData(
                    artwork,
                    MediaMetadata.PICTURE_TYPE_FRONT_COVER,
                )
                .build()
            mediaController.replaceMediaItem(
                currentIndex,
                current.buildUpon()
                    .setMediaMetadata(metadata)
                    .build(),
            )
            _state.value = _state.value.copy(artworkData = artwork)
            updateState()
        }
    }

    private fun toMediaItem(song: Song): MediaItem =
        MediaItem.Builder()
            .setUri(song.uri)
            .setMediaId(song.id.toString())
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .setArtworkUri(song.albumArtUri?.let(Uri::parse))
                    .build(),
            )
            .build()

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun updateState(queue: List<Song>? = null) {
        val mediaController = controller ?: return
        val currentItem = mediaController.currentMediaItem
        val resolvedQueue = queue ?: _state.value.queue
        val currentSong = if (currentItem == null && resolvedQueue.isEmpty()) {
            null
        } else {
            resolvedQueue.firstOrNull { it.id.toString() == currentItem?.mediaId }
                ?: currentItem?.toSong()
                ?: _state.value.currentSong
        }

        val isPlaying = mediaController.isPlaying
        val position = mediaController.currentPosition.coerceAtLeast(0L)
        val duration =
            mediaController.duration.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: 0L
        val shuffleEnabled = mediaController.shuffleModeEnabled
        val repeatModeInt = when (mediaController.repeatMode) {
            Player.REPEAT_MODE_ONE -> 2
            Player.REPEAT_MODE_ALL -> 1
            else -> 0
        }
        val playbackSpeed = mediaController.playbackParameters.speed

        val audioFormat = mediaController.currentTracks.groups
            .firstOrNull { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }
            ?.getTrackFormat(0)
        val audioBitrate = audioFormat?.bitrate?.takeIf { it > 0 } ?: 0
        val audioSampleRate = audioFormat?.sampleRate?.takeIf { it > 0 } ?: 0
        val audioChannelCount = audioFormat?.channelCount?.takeIf { it > 0 } ?: 0
        val audioBitDepth = if (
            androidx.media3.common.MimeTypes.AUDIO_ALAC.equals(audioFormat?.sampleMimeType, ignoreCase = true)
        ) {
            audioFormat?.initializationData
                ?.firstOrNull()
                ?.takeIf { it.size > 5 }
                ?.get(5)?.toInt()?.and(0xff)
                ?.takeIf { it == 16 || it == 24 || it == 32 } ?: 0
        } else {
            0
        }

        val persistKey = currentSong?.let {
            "${it.id}|$isPlaying|$shuffleEnabled|$repeatModeInt"
        }
        val stateChanged = persistKey != lastPersistedKey
        if (currentSong != null && stateChanged) {
            lastPersistedKey = persistKey
            lastPersistedElapsedMs = SystemClock.elapsedRealtime()
            artworkScope.launch(Dispatchers.IO) {
                preferences.saveLastPlayed(
                    song = currentSong,
                    positionMs = position,
                    durationMs = duration,
                    isPlaying = isPlaying,
                    shuffleEnabled = shuffleEnabled,
                    repeatMode = repeatModeInt,
                )
            }
        }
        val widgetKey = "$persistKey|${currentSong?.title}"
        val widgetChanged = widgetKey != lastWidgetKey
        lastWidgetKey = widgetKey
        _state.value = _state.value.copy(
            currentSong = currentSong,
            artworkData = _state.value.artworkData,
            isPlaying = isPlaying,
            positionMs = position,
            durationMs = duration,
            queue = resolvedQueue,
            queueIndex = mediaController.currentMediaItemIndex.takeIf { it in resolvedQueue.indices }
                ?: currentSong?.let(resolvedQueue::indexOf)
                ?: -1,
            hasPrevious = mediaController.hasPreviousMediaItem(),
            hasNext = mediaController.hasNextMediaItem(),
            shuffleEnabled = shuffleEnabled,
            repeatMode = when (repeatModeInt) {
                2 -> RepeatMode.ONE
                1 -> RepeatMode.ALL
                else -> RepeatMode.OFF
            },
            playbackSpeed = playbackSpeed,
            audioBitrate = audioBitrate,
            audioSampleRate = audioSampleRate,
            audioChannelCount = audioChannelCount,
            audioBitDepth = audioBitDepth,
            audioMimeType = audioFormat?.sampleMimeType,
        )
        if (widgetChanged) {
            scheduleWidgetUpdate(force = true)
        }
    }

    private fun MediaItem.toSong(): Song {
        val metadata = mediaMetadata
        val id = mediaId.toLongOrNull() ?: 0L
        val uri = localConfiguration?.uri?.toString().orEmpty()
        return Song(
            id = id,
            title = metadata.title?.toString().orEmpty()
                .ifBlank { appContext.getString(R.string.metadata_unknown_title) },
            artist = metadata.artist?.toString().orEmpty()
                .ifBlank { appContext.getString(R.string.metadata_unknown_artist) },
            album = metadata.albumTitle?.toString().orEmpty()
                .ifBlank { appContext.getString(R.string.metadata_unknown_album) },
            durationMs = 0L,
            uri = uri,
            albumArtUri = metadata.artworkUri?.toString(),
        )
    }

    private companion object {
        const val POSITION_SAVE_INTERVAL_MS = 5_000L
        const val WIDGET_UPDATE_INTERVAL_MS = 1_000L
    }
}

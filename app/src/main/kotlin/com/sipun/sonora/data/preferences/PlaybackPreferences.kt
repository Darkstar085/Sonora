package com.sipun.sonora.data.preferences

import android.content.Context
import androidx.core.content.edit
import com.sipun.sonora.R
import com.sipun.sonora.data.media.ReplayGainMode
import com.sipun.sonora.domain.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class PlaybackPreferences(context: Context) {
    private val appContext = context.applicationContext
    private val preferences =
        appContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    init {
        ensureInitialized(preferences)
    }

    val keepScreenAwakeFlow: StateFlow<Boolean> get() = _keepScreenAwake.asStateFlow()
    val normalizeVolumeFlow: StateFlow<Boolean> get() = _normalizeVolume.asStateFlow()
    val replayGainModeFlow: StateFlow<ReplayGainMode> get() = _replayGainMode.asStateFlow()
    val replayGainPreampDbFlow: StateFlow<Float> get() = _replayGainPreampDb.asStateFlow()
    val autoEmbedLyricsFlow: StateFlow<Boolean> get() = _autoEmbedLyrics.asStateFlow()
    val gaplessPlaybackFlow: StateFlow<Boolean> get() = _gaplessPlayback.asStateFlow()
    val crossfadeSecondsFlow: StateFlow<Int> get() = _crossfadeSeconds.asStateFlow()
    val playbackSpeedFlow: StateFlow<Float> get() = _playbackSpeed.asStateFlow()
    val listeningHistoryIdsFlow: StateFlow<List<Long>> get() = _listeningHistoryIds.asStateFlow()

    fun saveLastPlayed(
        song: Song,
        positionMs: Long = 0L,
        durationMs: Long = 0L,
        isPlaying: Boolean = false,
        shuffleEnabled: Boolean = false,
        repeatMode: Int = 0,
    ) {
        val currentHistory = _listeningHistoryIds.value
        val updatedHistory = if (currentHistory.firstOrNull() == song.id) {
            currentHistory
        } else {
            val mutable = currentHistory.toMutableList()
            mutable.remove(song.id)
            mutable.add(0, song.id)
            mutable.take(MAX_LISTENING_HISTORY)
        }
        val clampedPos = positionMs.coerceAtLeast(0L)
        val keepPositionIds = (updatedHistory + song.id).toSet()
        preferences.edit {
            putLong(LAST_PLAYED_ID, song.id)
            putString(LAST_PLAYED_TITLE, song.title)
            putString(LAST_PLAYED_ARTIST, song.artist)
            putString(LAST_PLAYED_ALBUM, song.album)
            putString(LAST_PLAYED_URI, song.uri)
            putString(LAST_PLAYED_ART, song.albumArtUri)
            putLong(LAST_PLAYED_POSITION, clampedPos)
            putLong(LAST_PLAYED_DURATION, durationMs.coerceAtLeast(0L))
            putBoolean(KEY_IS_PLAYING, isPlaying)
            putBoolean(KEY_SHUFFLE_ENABLED, shuffleEnabled)
            putInt(KEY_REPEAT_MODE, repeatMode)
            putLong("${LAST_PLAYED_POSITION}_${song.id}", clampedPos)
            val prefix = "${LAST_PLAYED_POSITION}_"
            preferences.all.keys.forEach { key ->
                if (key.startsWith(prefix)) {
                    val id = key.removePrefix(prefix).toLongOrNull()
                    if (id == null || id !in keepPositionIds) remove(key)
                }
            }
            if (updatedHistory !== currentHistory) {
                putString(LISTENING_HISTORY, updatedHistory.joinToString(","))
            }
        }
        if (updatedHistory !== currentHistory) {
            _listeningHistoryIds.value = updatedHistory
        }
    }

    fun savePlaybackPosition(
        songId: Long,
        positionMs: Long,
        durationMs: Long,
        isPlaying: Boolean,
    ) {
        val clampedPos = positionMs.coerceAtLeast(0L)
        preferences.edit {
            putLong(LAST_PLAYED_POSITION, clampedPos)
            putLong(LAST_PLAYED_DURATION, durationMs.coerceAtLeast(0L))
            putBoolean(KEY_IS_PLAYING, isPlaying)
            putLong("${LAST_PLAYED_POSITION}_$songId", clampedPos)
        }
    }

    fun isPlaying(): Boolean = preferences.getBoolean(KEY_IS_PLAYING, false)

    fun setIsPlaying(isPlaying: Boolean) {
        preferences.edit { putBoolean(KEY_IS_PLAYING, isPlaying) }
    }

    fun shuffleEnabled(): Boolean = preferences.getBoolean(KEY_SHUFFLE_ENABLED, false)

    fun repeatMode(): Int = preferences.getInt(KEY_REPEAT_MODE, 0)

    fun lastPlayedDurationMs(): Long = preferences.getLong(LAST_PLAYED_DURATION, 0L)

    fun listeningHistoryIds(): List<Long> = _listeningHistoryIds.value

    fun lastPlayed(): Song? {
        val uri = preferences.getString(LAST_PLAYED_URI, null) ?: return null
        return Song(
            id = preferences.getLong(LAST_PLAYED_ID, 0L),
            title = preferences.getString(LAST_PLAYED_TITLE, null).orEmpty()
                .ifBlank { appContext.getString(R.string.metadata_unknown_title) },
            artist = preferences.getString(LAST_PLAYED_ARTIST, null).orEmpty()
                .ifBlank { appContext.getString(R.string.metadata_unknown_artist) },
            album = preferences.getString(LAST_PLAYED_ALBUM, null).orEmpty()
                .ifBlank { appContext.getString(R.string.metadata_unknown_album) },
            durationMs = preferences.getLong(LAST_PLAYED_DURATION, 0L),
            uri = uri,
            albumArtUri = preferences.getString(LAST_PLAYED_ART, null),
        )
    }

    fun lastPlayedPositionMs(): Long =
        preferences.getLong(LAST_PLAYED_POSITION, 0L)

    fun lastPlayedPositionMs(songId: Long): Long =
        preferences.getLong("${LAST_PLAYED_POSITION}_$songId", 0L)

    fun resumePlayback(): Boolean =
        preferences.getBoolean(KEY_RESUME_PLAYBACK, false)

    fun setResumePlayback(enabled: Boolean) {
        preferences.edit { putBoolean(KEY_RESUME_PLAYBACK, enabled) }
    }

    fun gaplessPlayback(): Boolean = _gaplessPlayback.value

    fun setGaplessPlayback(enabled: Boolean) {
        preferences.edit { putBoolean(KEY_GAPLESS_PLAYBACK, enabled) }
        _gaplessPlayback.value = enabled
    }

    fun crossfadeSeconds(): Int = _crossfadeSeconds.value

    fun setCrossfadeSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, MAX_CROSSFADE_SECONDS)
        preferences.edit {
            putInt(KEY_CROSSFADE_SECONDS, clamped)
        }
        _crossfadeSeconds.value = clamped
    }

    fun normalizeVolume(): Boolean = _normalizeVolume.value

    fun setNormalizeVolume(enabled: Boolean) {
        val mode = if (enabled) ReplayGainMode.TRACK else ReplayGainMode.OFF
        setReplayGainMode(mode)
    }

    fun replayGainMode(): ReplayGainMode = _replayGainMode.value

    fun setReplayGainMode(mode: ReplayGainMode) {
        val enabled = mode != ReplayGainMode.OFF
        preferences.edit {
            putString(KEY_REPLAYGAIN_MODE, mode.key)
            putBoolean(KEY_NORMALIZE_VOLUME, enabled)
        }
        _replayGainMode.value = mode
        _normalizeVolume.value = enabled
    }

    fun replayGainPreampDb(): Float = _replayGainPreampDb.value

    fun setReplayGainPreampDb(db: Float) {
        val clamped = db.coerceIn(-6f, 6f)
        preferences.edit { putFloat(KEY_REPLAYGAIN_PREAMP_DB, clamped) }
        _replayGainPreampDb.value = clamped
    }

    fun autoEmbedLyrics(): Boolean = _autoEmbedLyrics.value

    fun setAutoEmbedLyrics(enabled: Boolean) {
        preferences.edit { putBoolean(KEY_AUTO_EMBED_LYRICS, enabled) }
        _autoEmbedLyrics.value = enabled
    }

    fun keepScreenAwake(): Boolean = _keepScreenAwake.value

    fun setKeepScreenAwake(enabled: Boolean) {
        preferences.edit { putBoolean(KEY_KEEP_SCREEN_AWAKE, enabled) }
        _keepScreenAwake.value = enabled
    }

    fun playbackSpeed(): Float = _playbackSpeed.value

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        preferences.edit { putFloat(KEY_PLAYBACK_SPEED, clamped) }
        _playbackSpeed.value = clamped
    }

    fun clearLastPlayed() {
        preferences.edit {
            remove(LAST_PLAYED_ID)
            remove(LAST_PLAYED_TITLE)
            remove(LAST_PLAYED_ARTIST)
            remove(LAST_PLAYED_ALBUM)
            remove(LAST_PLAYED_URI)
            remove(LAST_PLAYED_ART)
            remove(LAST_PLAYED_POSITION)
            remove(LAST_PLAYED_DURATION)
            putBoolean(KEY_IS_PLAYING, false)
            remove(KEY_SHUFFLE_ENABLED)
            remove(KEY_REPEAT_MODE)
        }
    }

    private companion object {
        const val FILE_NAME = "sonora_preferences"
        const val LAST_PLAYED_ID = "last_played_id"
        const val LAST_PLAYED_TITLE = "last_played_title"
        const val LAST_PLAYED_ARTIST = "last_played_artist"
        const val LAST_PLAYED_ALBUM = "last_played_album"
        const val LAST_PLAYED_URI = "last_played_uri"
        const val LAST_PLAYED_ART = "last_played_art"
        const val LAST_PLAYED_POSITION = "last_played_position"
        const val LAST_PLAYED_DURATION = "last_played_duration"
        const val KEY_IS_PLAYING = "key_is_playing"
        const val KEY_SHUFFLE_ENABLED = "key_shuffle_enabled"
        const val KEY_REPEAT_MODE = "key_repeat_mode"
        const val LISTENING_HISTORY = "listening_history"
        const val KEY_RESUME_PLAYBACK = "resume_playback"
        const val KEY_GAPLESS_PLAYBACK = "gapless_playback"
        const val KEY_CROSSFADE_SECONDS = "crossfade_seconds"
        const val KEY_NORMALIZE_VOLUME = "normalize_volume"
        const val KEY_REPLAYGAIN_MODE = "replaygain_mode"
        const val KEY_REPLAYGAIN_PREAMP_DB = "replaygain_preamp_db"
        const val KEY_AUTO_EMBED_LYRICS = "auto_embed_lyrics"
        const val KEY_KEEP_SCREEN_AWAKE = "keep_screen_awake"
        const val KEY_PLAYBACK_SPEED = "playback_speed"
        const val MAX_LISTENING_HISTORY = 10
        const val MAX_CROSSFADE_SECONDS = 12

        @Volatile
        private var initialized = false
        private val _keepScreenAwake = MutableStateFlow(false)
        private val _normalizeVolume = MutableStateFlow(false)
        private val _replayGainMode = MutableStateFlow(ReplayGainMode.OFF)
        private val _replayGainPreampDb = MutableStateFlow(0f)
        private val _autoEmbedLyrics = MutableStateFlow(false)
        private val _gaplessPlayback = MutableStateFlow(true)
        private val _crossfadeSeconds = MutableStateFlow(2)
        private val _playbackSpeed = MutableStateFlow(1f)
        private val _listeningHistoryIds = MutableStateFlow<List<Long>>(emptyList())

        fun ensureInitialized(prefs: android.content.SharedPreferences) {
            if (initialized) return
            synchronized(this) {
                if (initialized) return
                _keepScreenAwake.value = prefs.getBoolean(KEY_KEEP_SCREEN_AWAKE, false)
                val savedNormalize = prefs.getBoolean(KEY_NORMALIZE_VOLUME, false)
                val savedModeKey = prefs.getString(KEY_REPLAYGAIN_MODE, null)
                val resolvedMode = when {
                    savedModeKey != null -> ReplayGainMode.fromKey(savedModeKey)
                    savedNormalize -> ReplayGainMode.TRACK
                    else -> ReplayGainMode.OFF
                }
                _replayGainMode.value = resolvedMode
                _normalizeVolume.value = resolvedMode != ReplayGainMode.OFF
                _replayGainPreampDb.value = prefs.getFloat(KEY_REPLAYGAIN_PREAMP_DB, 0f).coerceIn(-6f, 6f)
                _autoEmbedLyrics.value = prefs.getBoolean(KEY_AUTO_EMBED_LYRICS, false)
                _gaplessPlayback.value = prefs.getBoolean(KEY_GAPLESS_PLAYBACK, true)
                _crossfadeSeconds.value =
                    prefs.getInt(KEY_CROSSFADE_SECONDS, 2).coerceIn(0, MAX_CROSSFADE_SECONDS)
                _playbackSpeed.value = prefs.getFloat(KEY_PLAYBACK_SPEED, 1f).coerceIn(0.25f, 3.0f)
                _listeningHistoryIds.value = prefs.getString(LISTENING_HISTORY, null)
                    ?.split(',')
                    ?.mapNotNull(String::toLongOrNull)
                    .orEmpty()
                initialized = true
            }
        }
    }
}

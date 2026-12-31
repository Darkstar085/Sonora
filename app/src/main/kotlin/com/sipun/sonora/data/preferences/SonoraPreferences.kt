package com.sipun.sonora.data.preferences

import android.content.Context
import com.sipun.sonora.data.media.ReplayGainMode
import com.sipun.sonora.domain.Song
import kotlinx.coroutines.flow.StateFlow

data class SonoraPlaylist(
    val id: String,
    val name: String,
    val songIds: List<Long>,
)

/**
 * Compatibility facade over the focused preference stores.
 *
 * Library state and playback state remain in the same SharedPreferences file
 * and use the same keys so existing app data remains compatible.
 */
class SonoraPreferences(context: Context) {
    private val library = LibraryPreferences(context)
    private val playback = PlaybackPreferences(context)

    val favoriteIdsFlow: StateFlow<Set<Long>> get() = library.favoriteIdsFlow
    val playlistsFlow: StateFlow<List<SonoraPlaylist>> get() = library.playlistsFlow
    val excludedFoldersFlow: StateFlow<Set<String>> get() = library.excludedFoldersFlow
    val keepScreenAwakeFlow: StateFlow<Boolean> get() = playback.keepScreenAwakeFlow
    val normalizeVolumeFlow: StateFlow<Boolean> get() = playback.normalizeVolumeFlow
    val replayGainModeFlow: StateFlow<ReplayGainMode> get() = playback.replayGainModeFlow
    val replayGainPreampDbFlow: StateFlow<Float> get() = playback.replayGainPreampDbFlow
    val autoEmbedLyricsFlow: StateFlow<Boolean> get() = playback.autoEmbedLyricsFlow
    val gaplessPlaybackFlow: StateFlow<Boolean> get() = playback.gaplessPlaybackFlow
    val crossfadeSecondsFlow: StateFlow<Int> get() = playback.crossfadeSecondsFlow
    val playbackSpeedFlow: StateFlow<Float> get() = playback.playbackSpeedFlow
    val listeningHistoryIdsFlow: StateFlow<List<Long>> get() = playback.listeningHistoryIdsFlow

    fun favoriteIds(): Set<Long> = library.favoriteIds()

    fun sortOption(scope: String): String = library.sortOption(scope)

    fun setSortOption(scope: String, option: String) = library.setSortOption(scope, option)

    fun saveLastPlayed(
        song: Song,
        positionMs: Long = 0L,
        durationMs: Long = 0L,
        isPlaying: Boolean = false,
        shuffleEnabled: Boolean = false,
        repeatMode: Int = 0,
    ) = playback.saveLastPlayed(
        song = song,
        positionMs = positionMs,
        durationMs = durationMs,
        isPlaying = isPlaying,
        shuffleEnabled = shuffleEnabled,
        repeatMode = repeatMode,
    )

    fun savePlaybackPosition(
        songId: Long,
        positionMs: Long,
        durationMs: Long,
        isPlaying: Boolean,
    ) = playback.savePlaybackPosition(
        songId = songId,
        positionMs = positionMs,
        durationMs = durationMs,
        isPlaying = isPlaying,
    )

    fun isPlaying(): Boolean = playback.isPlaying()

    fun setIsPlaying(isPlaying: Boolean) = playback.setIsPlaying(isPlaying)

    fun shuffleEnabled(): Boolean = playback.shuffleEnabled()

    fun repeatMode(): Int = playback.repeatMode()

    fun lastPlayedDurationMs(): Long = playback.lastPlayedDurationMs()

    fun lastPlayedPositionMs(): Long = playback.lastPlayedPositionMs()

    fun lastPlayedPositionMs(songId: Long): Long =
        playback.lastPlayedPositionMs(songId)

    fun resumePlayback(): Boolean = playback.resumePlayback()

    fun setResumePlayback(enabled: Boolean) = playback.setResumePlayback(enabled)

    fun gaplessPlayback(): Boolean = playback.gaplessPlayback()

    fun setGaplessPlayback(enabled: Boolean) = playback.setGaplessPlayback(enabled)

    fun crossfadeSeconds(): Int = playback.crossfadeSeconds()

    fun setCrossfadeSeconds(seconds: Int) = playback.setCrossfadeSeconds(seconds)

    fun normalizeVolume(): Boolean = playback.normalizeVolume()

    fun setNormalizeVolume(enabled: Boolean) = playback.setNormalizeVolume(enabled)

    fun replayGainMode(): ReplayGainMode = playback.replayGainMode()

    fun setReplayGainMode(mode: ReplayGainMode) = playback.setReplayGainMode(mode)

    fun replayGainPreampDb(): Float = playback.replayGainPreampDb()

    fun setReplayGainPreampDb(db: Float) = playback.setReplayGainPreampDb(db)

    fun autoEmbedLyrics(): Boolean = playback.autoEmbedLyrics()

    fun setAutoEmbedLyrics(enabled: Boolean) = playback.setAutoEmbedLyrics(enabled)

    fun keepScreenAwake(): Boolean = playback.keepScreenAwake()

    fun setKeepScreenAwake(enabled: Boolean) = playback.setKeepScreenAwake(enabled)

    fun playbackSpeed(): Float = playback.playbackSpeed()

    fun setPlaybackSpeed(speed: Float) = playback.setPlaybackSpeed(speed)

    fun listeningHistoryIds(): List<Long> = playback.listeningHistoryIds()

    fun lastPlayed(): Song? = playback.lastPlayed()

    fun clearLastPlayed() = playback.clearLastPlayed()

    fun toggleFavorite(songId: Long): Boolean = library.toggleFavorite(songId)

    fun playlists(): List<SonoraPlaylist> = library.playlists()

    fun createPlaylist(name: String): SonoraPlaylist? = library.createPlaylist(name)

    fun deletePlaylist(id: String) = library.deletePlaylist(id)

    fun addToPlaylist(playlistId: String, songId: Long) =
        library.addToPlaylist(playlistId, songId)

    fun removeFromPlaylist(playlistId: String, songId: Long) =
        library.removeFromPlaylist(playlistId, songId)

    fun excludedFolders(): Set<String> = library.excludedFolders()
    fun setExcludedFolders(folders: Set<String>) = library.setExcludedFolders(folders)
    fun addExcludedFolder(folder: String) = library.addExcludedFolder(folder)
    fun removeExcludedFolder(folder: String) = library.removeExcludedFolder(folder)
}

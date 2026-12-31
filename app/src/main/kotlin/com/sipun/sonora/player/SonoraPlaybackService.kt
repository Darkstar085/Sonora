package com.sipun.sonora.player

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.Metadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import androidx.media3.extractor.mp3.Mp3InfoReplayGain
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.sipun.sonora.MainActivity
import com.sipun.sonora.R
import com.sipun.sonora.data.preferences.SonoraPreferences
import kotlin.math.log10
import kotlin.math.pow

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class SonoraPlaybackService : MediaSessionService() {
    private val preferences by lazy { SonoraPreferences(applicationContext) }
    private val transitionHandler = Handler(Looper.getMainLooper())
    private val nonGaplessResumeRunnable = Runnable { activePlayer?.play() }
    private val audioBecomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: Intent?) {
            if (intent?.action != AudioManager.ACTION_AUDIO_BECOMING_NOISY) return
            cancelCrossfade()
            activePlayer?.pause()
        }
    }
    private val audioAttributes = androidx.media3.common.AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()
    private val mediaSessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val defaultResult = super.onConnect(session, controller)
            if (!defaultResult.isAccepted || controller.isTrusted) return defaultResult

            val playbackCommands = defaultResult.availablePlayerCommands.buildUpon()
                .add(Player.COMMAND_GET_METADATA)
                .add(Player.COMMAND_GET_CURRENT_MEDIA_ITEM)
                .add(Player.COMMAND_GET_TIMELINE)
                .add(Player.COMMAND_PLAY_PAUSE)
                .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                .add(Player.COMMAND_SEEK_TO_NEXT)
                .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                .add(Player.COMMAND_SEEK_BACK)
                .add(Player.COMMAND_SEEK_FORWARD)
                .build()

            return MediaSession.ConnectionResult.accept(
                defaultResult.availableSessionCommands,
                playbackCommands,
            )
        }
    }
    private var mediaSession: MediaSession? = null
    private var activePlayer: ExoPlayer? = null
    private var crossfadePlayer: ExoPlayer? = null
    private var crossfadeFromIndex = C.INDEX_UNSET
    private var crossfadeTargetIndex = C.INDEX_UNSET
    private var crossfadeStartElapsedMs = 0L
    private var crossfadeDurationMs = 0L
    private val normalizationVolumes = mutableMapOf<ExoPlayer, Float>()
    private val normalizationEffects = mutableMapOf<ExoPlayer, LoudnessEnhancer?>()
    private val normalizationAppliedGainMb = mutableMapOf<ExoPlayer, Int>()
    private val normalizationMetadata = mutableMapOf<ExoPlayer, Metadata>()

    override fun onCreate() {
        super.onCreate()
        ContextCompat.registerReceiver(
            this,
            audioBecomingNoisyReceiver,
            IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        setForegroundServiceTimeoutMs(120_000L)

        val initialPlayer = buildPlayer(handleAudioFocus = true)
        activePlayer = initialPlayer
        initialPlayer.addListener(serviceListener)
        addNormalizationListener(initialPlayer)

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(NOTIFICATION_CHANNEL_ID)
            .setChannelName(R.string.app_name)
            .build()
            .also { it.setSmallIcon(R.drawable.sonora_launcher_monochrome) }

        setMediaNotificationProvider(notificationProvider)

        mediaSession = MediaSession.Builder(this, initialPlayer)
            .setCallback(mediaSessionCallback)
            .setSessionActivity(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .build()

        addSession(mediaSession!!)
        transitionHandler.post(transitionRunnable)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        unregisterReceiver(audioBecomingNoisyReceiver)
        transitionHandler.removeCallbacks(transitionRunnable)
        transitionHandler.removeCallbacks(nonGaplessResumeRunnable)
        cancelCrossfade()
        preferences.setIsPlaying(false)
        com.sipun.sonora.widget.SonoraWidgetProvider.updateAllWidgets(this)
        mediaSession?.release()
        mediaSession = null
        releasePlayer(activePlayer)
        activePlayer = null
        super.onDestroy()
    }

    private fun buildPlayer(handleAudioFocus: Boolean): ExoPlayer =
        ExoPlayer.Builder(this)
            .setRenderersFactory(SonoraRenderersFactory(this))
            .setHandleAudioBecomingNoisy(false)
            .setAudioAttributes(audioAttributes, handleAudioFocus)
            .setPauseAtEndOfMediaItems(
                preferences.crossfadeSeconds() == 0 && !preferences.gaplessPlayback(),
            )
            .build()

    private val serviceListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isPlaying && crossfadePlayer != null) {
                cancelCrossfade()
            }
            if (isPlaying) {
                transitionHandler.removeCallbacks(transitionRunnable)
                transitionHandler.post(transitionRunnable)
            }
        }

        override fun onMediaItemTransition(
            mediaItem: androidx.media3.common.MediaItem?,
            reason: Int,
        ) {
            transitionHandler.removeCallbacks(nonGaplessResumeRunnable)
            val active = activePlayer ?: return
            normalizationMetadata.remove(active)
            clearNormalization(active)

            if (crossfadePlayer != null) {
                when {
                    active.currentMediaItemIndex == crossfadeTargetIndex &&
                            reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO -> {
                        active.volume = 0f
                    }

                    active.currentMediaItemIndex != crossfadeFromIndex -> {
                        cancelCrossfade()
                        active.volume = normalizationVolumes[active] ?: 1f
                    }
                }
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (!playWhenReady && reason != Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
                transitionHandler.removeCallbacks(nonGaplessResumeRunnable)
            }
            if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS) {
                cancelCrossfade()
            }
            if (!playWhenReady &&
                reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM &&
                preferences.crossfadeSeconds() == 0 &&
                !preferences.gaplessPlayback()
            ) {
                transitionHandler.removeCallbacks(nonGaplessResumeRunnable)
                transitionHandler.postDelayed(
                    nonGaplessResumeRunnable,
                    NON_GAPLESS_DELAY_MS,
                )
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                transitionHandler.removeCallbacks(nonGaplessResumeRunnable)
            }
        }

        override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
            if (playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS) {
                cancelCrossfade()
            }
        }

        override fun onTimelineChanged(
            timeline: androidx.media3.common.Timeline,
            reason: Int,
        ) {
            if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED && crossfadePlayer != null) {
                cancelCrossfade()
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            if (crossfadePlayer != null) cancelCrossfade()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            if (crossfadePlayer != null) cancelCrossfade()
        }
    }

    private val transitionRunnable = object : Runnable {
        override fun run() {
            val active = activePlayer
            var delayMs = IDLE_TICK_MS

            if (active != null) {
                val crossfadeMs = preferences.crossfadeSeconds() * 1_000L
                active.pauseAtEndOfMediaItems = crossfadeMs == 0L && !preferences.gaplessPlayback()

                val normalizeEnabled = preferences.normalizeVolume()
                val metadata = normalizationMetadata[active]
                if (normalizeEnabled && metadata != null) {
                    applyNormalization(active, metadata)
                } else if (!normalizeEnabled) {
                    clearNormalization(active)
                }

                if (crossfadePlayer != null) {
                    updateCrossfade(active)
                    delayMs = TRANSITION_TICK_MS
                } else if (active.isPlaying) {
                    if (crossfadeMs > 0L) {
                        maybePrepareCrossfade(active, crossfadeMs)
                    }
                    val baseVolume = normalizationVolumes[active] ?: 1f
                    if (active.volume != baseVolume) active.volume = baseVolume
                    delayMs = if (crossfadePlayer != null) TRANSITION_TICK_MS else ACTIVE_TICK_MS
                }
            }

            transitionHandler.postDelayed(this, delayMs)
        }
    }

    private fun maybePrepareCrossfade(active: ExoPlayer, crossfadeMs: Long) {
        if (!active.isPlaying || active.currentMediaItemIndex < 0) return
        if (active.repeatMode == Player.REPEAT_MODE_ONE || active.shuffleModeEnabled) return

        val duration = active.duration
        if (duration == C.TIME_UNSET || duration <= 0L) return

        val remaining = ((duration - active.currentPosition) / active.playbackParameters.speed.coerceAtLeast(0.25f)).toLong()
        val prepareThreshold = crossfadeMs + PREPARE_BUFFER_MS
        if (remaining !in 0..prepareThreshold || !active.hasNextMediaItem()) return

        val nextIndex = active.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET || nextIndex == active.currentMediaItemIndex) return

        val items = List(active.mediaItemCount) { active.getMediaItemAt(it) }
        val next = buildPlayer(handleAudioFocus = false)

        next.setMediaItems(items, nextIndex, 0L)
        addNormalizationListener(next)
        next.repeatMode = active.repeatMode
        next.playbackParameters = active.playbackParameters
        next.volume = 0f
        next.prepare()

        crossfadePlayer = next
        crossfadeFromIndex = active.currentMediaItemIndex
        crossfadeTargetIndex = nextIndex
        crossfadeStartElapsedMs = 0L
        crossfadeDurationMs = crossfadeMs
    }

    private fun updateCrossfade(active: ExoPlayer) {
        val next = crossfadePlayer ?: return

        if (next.playerError != null || !active.isPlaying) {
            cancelCrossfade()
            return
        }

        if (active.currentMediaItemIndex == crossfadeTargetIndex) {
            finalizeCrossfade(active, next)
            return
        }

        if (active.currentMediaItemIndex != crossfadeFromIndex) {
            cancelCrossfade()
            return
        }

        val duration = active.duration
        if (duration == C.TIME_UNSET || duration <= 0L) {
            cancelCrossfade()
            return
        }
        val remaining = ((duration - active.currentPosition) / active.playbackParameters.speed.coerceAtLeast(0.25f)).toLong()
        if (crossfadeStartElapsedMs == 0L) {
            if (remaining <= crossfadeDurationMs) {
                next.play()
            }
            if (!next.isPlaying) return
            crossfadeStartElapsedMs = SystemClock.elapsedRealtime()
        } else if (!next.isPlaying) {
            return
        }

        val elapsed = SystemClock.elapsedRealtime() - crossfadeStartElapsedMs
        val progress = (elapsed.toFloat() / crossfadeDurationMs.coerceAtLeast(1L))
            .coerceIn(0f, 1f)

        val activeBaseVolume = normalizationVolumes[active] ?: 1f
        val nextBaseVolume = normalizationVolumes[next] ?: 1f
        active.volume = activeBaseVolume * (1f - progress)
        next.volume = nextBaseVolume * progress

        if (progress >= 1f) {
            finalizeCrossfade(active, next)
        }
    }

    private fun finalizeCrossfade(oldPlayer: ExoPlayer, nextPlayer: ExoPlayer) {
        nextPlayer.setAudioAttributes(audioAttributes, true)
        nextPlayer.volume = normalizationVolumes[nextPlayer] ?: 1f
        nextPlayer.addListener(serviceListener)
        mediaSession?.setPlayer(nextPlayer)
        activePlayer = nextPlayer

        oldPlayer.removeListener(serviceListener)
        releasePlayer(oldPlayer)

        crossfadePlayer = null
        crossfadeFromIndex = C.INDEX_UNSET
        crossfadeTargetIndex = C.INDEX_UNSET
        crossfadeStartElapsedMs = 0L
        crossfadeDurationMs = 0L
    }

    private fun cancelCrossfade() {
        crossfadePlayer?.let { next ->
            releasePlayer(next)
        }
        crossfadePlayer = null
        crossfadeFromIndex = C.INDEX_UNSET
        crossfadeTargetIndex = C.INDEX_UNSET
        crossfadeStartElapsedMs = 0L
        crossfadeDurationMs = 0L
        activePlayer?.volume = activePlayer?.let { normalizationVolumes[it] ?: 1f } ?: 1f
    }

    private fun addNormalizationListener(player: ExoPlayer) {
        player.addListener(object : Player.Listener {
            override fun onMetadata(metadata: Metadata) {
                normalizationMetadata[player] = metadata
                applyNormalization(player, metadata)
            }
        })
    }

    private fun applyNormalization(player: ExoPlayer, metadata: Metadata) {
        val mode = preferences.replayGainMode()
        if (mode == com.sipun.sonora.data.media.ReplayGainMode.OFF) {
            clearNormalization(player)
            return
        }

        var trackGain: Float? = null
        var albumGain: Float? = null
        var trackPeak: Float? = null
        var albumPeak: Float? = null

        for (index in 0 until metadata.length()) {
            when (val entry = metadata[index]) {
                is TextInformationFrame -> {
                    when (entry.description?.trim()?.uppercase()) {
                        "REPLAYGAIN_TRACK_GAIN" -> trackGain = entry.values.firstOrNull()?.let(::parseGainDb)
                        "REPLAYGAIN_ALBUM_GAIN" -> albumGain = entry.values.firstOrNull()?.let(::parseGainDb)
                        "REPLAYGAIN_TRACK_PEAK" -> trackPeak = entry.values.firstOrNull()?.toFloatOrNull()
                        "REPLAYGAIN_ALBUM_PEAK" -> albumPeak = entry.values.firstOrNull()?.toFloatOrNull()
                    }
                }

                is androidx.media3.extractor.metadata.vorbis.VorbisComment -> {
                    when (entry.key.trim().uppercase()) {
                        "REPLAYGAIN_TRACK_GAIN" -> trackGain = parseGainDb(entry.value)
                        "REPLAYGAIN_ALBUM_GAIN" -> albumGain = parseGainDb(entry.value)
                        "REPLAYGAIN_TRACK_PEAK" -> trackPeak = entry.value.toFloatOrNull()
                        "REPLAYGAIN_ALBUM_PEAK" -> albumPeak = entry.value.toFloatOrNull()
                    }
                }

                is Mp3InfoReplayGain -> {
                    val radioField = listOfNotNull(entry.field1, entry.field2)
                        .firstOrNull { it.name == Mp3InfoReplayGain.GainField.NAME_RADIO }
                    val albumField = listOfNotNull(entry.field1, entry.field2)
                        .firstOrNull { it.name == Mp3InfoReplayGain.GainField.NAME_AUDIOPHILE }
                    if (radioField != null && trackGain == null) trackGain = radioField.gain
                    if (albumField != null && albumGain == null) albumGain = albumField.gain
                    if (entry.peak > 0f && trackPeak == null) trackPeak = entry.peak
                }
            }
        }

        val info = com.sipun.sonora.data.media.ReplayGainInfo(
            trackGainDb = trackGain,
            albumGainDb = albumGain,
            trackPeak = trackPeak,
            albumPeak = albumPeak,
        )
        val safeGain = com.sipun.sonora.data.media.AudioTechnicalInfo.computeSafeReplayGainDb(
            mode = mode,
            info = info,
            preampDb = preferences.replayGainPreampDb(),
        ) ?: run {
            clearNormalization(player)
            return
        }

        if (safeGain <= 0f) {
            releaseNormalizationEffect(player)
            normalizationVolumes[player] = dbToLinear(safeGain)
            player.volume = normalizationVolumes[player] ?: 1f
        } else {
            normalizationVolumes[player] = 1f
            val sessionId = player.audioSessionId
            if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) {
                releaseNormalizationEffect(player)
                player.volume = 1f
                return
            }
            try {
                val targetGainMb = (safeGain * 100f).toInt()
                val existing = normalizationEffects[player]
                if (existing == null || normalizationAppliedGainMb[player] != targetGainMb) {
                    val enhancer = existing ?: LoudnessEnhancer(sessionId).also {
                        normalizationEffects[player] = it
                    }
                    enhancer.setTargetGain(targetGainMb)
                    enhancer.enabled = true
                    normalizationAppliedGainMb[player] = targetGainMb
                }
                player.volume = 1f
            } catch (_: RuntimeException) {
                releaseNormalizationEffect(player)
                player.volume = 1f
            }
        }
    }

    private fun clearNormalization(player: ExoPlayer) {
        releaseNormalizationEffect(player)
        normalizationVolumes[player] = 1f
        if (crossfadePlayer == null && player.volume != 1f) {
            player.volume = 1f
        }
    }

    private fun releaseNormalizationEffect(player: ExoPlayer) {
        normalizationAppliedGainMb.remove(player)
        normalizationEffects.remove(player)?.let { effect ->
            try {
                effect.enabled = false
            } catch (_: RuntimeException) {
            }
            effect.release()
        }
    }

    private fun releasePlayer(player: ExoPlayer?) {
        if (player == null) return
        releaseNormalizationEffect(player)
        normalizationVolumes.remove(player)
        normalizationMetadata.remove(player)
        player.removeListener(serviceListener)
        player.stop()
        player.release()
    }

    private fun parseGainDb(value: String): Float? =
        value.trim().removeSuffix("dB").trim().toFloatOrNull()

    private fun dbToLinear(db: Float): Float =
        10f.pow(db / 20f).coerceIn(0f, 1f)

    private companion object {
        private const val NOTIFICATION_CHANNEL_ID = "sonora_playback"
        private const val TRANSITION_TICK_MS = 50L
        private const val ACTIVE_TICK_MS = 250L
        private const val IDLE_TICK_MS = 1_000L
        private const val PREPARE_BUFFER_MS = 3_000L
        private const val NON_GAPLESS_DELAY_MS = 350L
    }
}

package com.sipun.sonora.widget

import android.app.PendingIntent
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.sipun.sonora.MainActivity
import com.sipun.sonora.R
import com.sipun.sonora.data.preferences.AccentGradient
import com.sipun.sonora.data.preferences.AccentStyle
import com.sipun.sonora.data.preferences.AppTheme
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.data.preferences.ThemePreferences
import com.sipun.sonora.domain.Song
import com.sipun.sonora.player.ArtworkLoader
import com.sipun.sonora.player.SonoraPlaybackService
import com.sipun.sonora.ui.theme.wallpaperPalette
import java.io.InputStream
import java.util.Locale

class SonoraWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_PLAY_PAUSE -> withMediaController(context) { controller ->
                if (controller.isPlaying) {
                    controller.pause()
                } else if (controller.currentMediaItem != null) {
                    controller.play()
                } else {
                    val prefs = SonoraPreferences(context)
                    prefs.lastPlayed()?.let { song ->
                        controller.setMediaItem(
                            MediaItem.Builder()
                                .setUri(song.uri)
                                .setMediaId(song.id.toString())
                                .setMediaMetadata(
                                    MediaMetadata.Builder()
                                        .setTitle(song.title)
                                        .setArtist(song.artist)
                                        .setAlbumTitle(song.album)
                                        .setArtworkUri(song.albumArtUri?.let(String::toUri))
                                        .build(),
                                )
                                .build(),
                            if (prefs.resumePlayback()) prefs.lastPlayedPositionMs()
                                .coerceAtLeast(0L) else 0L,
                        )
                        controller.prepare()
                        controller.play()
                    }
                }
            }

            ACTION_WIDGET_SKIP_NEXT -> withMediaController(context) { controller ->
                if (controller.hasNextMediaItem()) controller.seekToNextMediaItem()
            }

            ACTION_WIDGET_SKIP_PREVIOUS -> withMediaController(context) { controller ->
                if (controller.currentPosition > 3_000L) controller.seekTo(0L)
                else if (controller.hasPreviousMediaItem()) controller.seekToPreviousMediaItem()
            }

            ACTION_WIDGET_TOGGLE_SHUFFLE -> withMediaController(context) { controller ->
                controller.shuffleModeEnabled = !controller.shuffleModeEnabled
            }

            ACTION_WIDGET_CYCLE_REPEAT -> withMediaController(context) { controller ->
                controller.repeatMode = when (controller.repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_PLAY_PAUSE = "com.sipun.sonora.ACTION_WIDGET_PLAY_PAUSE"
        const val ACTION_WIDGET_SKIP_NEXT = "com.sipun.sonora.ACTION_WIDGET_SKIP_NEXT"
        const val ACTION_WIDGET_SKIP_PREVIOUS = "com.sipun.sonora.ACTION_WIDGET_SKIP_PREVIOUS"
        const val ACTION_WIDGET_TOGGLE_SHUFFLE = "com.sipun.sonora.ACTION_WIDGET_TOGGLE_SHUFFLE"
        const val ACTION_WIDGET_CYCLE_REPEAT = "com.sipun.sonora.ACTION_WIDGET_CYCLE_REPEAT"

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, SonoraWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            for (id in appWidgetIds) {
                updateWidget(context, appWidgetManager, id)
            }
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_sonora_4x2)
            val preferences = SonoraPreferences(context)
            val accentColor = getPrimaryAccentColor(context)
            val song = preferences.lastPlayed()
            val isPlaying = preferences.isPlaying()
            val shuffleEnabled = preferences.shuffleEnabled()
            val repeatMode = preferences.repeatMode()
            val positionMs = preferences.lastPlayedPositionMs()
            val durationMs = preferences.lastPlayedDurationMs()

            val defaultInactiveColor =
                ContextCompat.getColor(context, R.color.widget_m3_on_surface_variant)

            views.setInt(R.id.widget_btn_play_pause_bg, "setColorFilter", accentColor)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(
                    R.id.widget_progress,
                    "setProgressTintList",
                    ColorStateList.valueOf(accentColor),
                )
            }

            val shuffleColor = if (shuffleEnabled) accentColor else defaultInactiveColor
            views.setInt(R.id.widget_btn_shuffle, "setColorFilter", shuffleColor)

            val repeatColor = if (repeatMode > 0) accentColor else defaultInactiveColor
            views.setInt(R.id.widget_btn_repeat, "setColorFilter", repeatColor)
            views.setImageViewResource(
                R.id.widget_btn_repeat,
                if (repeatMode == 2) R.drawable.ic_widget_repeat_one else R.drawable.ic_widget_repeat,
            )

            if (song != null) {
                views.setTextViewText(R.id.widget_song_title, song.title)
                val artistAlbumText = if (song.artist.isNotBlank() && song.album.isNotBlank()) {
                    "${song.artist} • ${song.album}"
                } else {
                    song.artist.ifBlank { song.album }
                }
                views.setTextViewText(R.id.widget_song_artist, artistAlbumText)

                views.setTextViewText(R.id.widget_time_current, formatTime(positionMs))
                views.setTextViewText(R.id.widget_time_total, formatTime(durationMs))

                val progress = if (durationMs > 0L) {
                    ((positionMs.toFloat() / durationMs.toFloat()) * 100).toInt().coerceIn(0, 100)
                } else {
                    0
                }
                views.setProgressBar(R.id.widget_progress, 100, progress, false)

                views.setImageViewResource(
                    R.id.widget_btn_play_pause,
                    if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                )

                val artworkBitmap = loadArtworkBitmap(context, song)
                if (artworkBitmap != null) {
                    views.setImageViewBitmap(R.id.widget_artwork, artworkBitmap)
                    views.setViewVisibility(R.id.widget_artwork_icon, View.GONE)
                } else {
                    views.setImageViewResource(R.id.widget_artwork, R.drawable.widget_artwork_bg)
                    views.setViewVisibility(R.id.widget_artwork_icon, View.VISIBLE)
                }
            } else {
                val timePlaceholder = context.getString(R.string.widget_time_placeholder)
                views.setTextViewText(R.id.widget_song_title, context.getString(R.string.widget_default_title))
                views.setTextViewText(R.id.widget_song_artist, context.getString(R.string.widget_default_subtitle))
                views.setTextViewText(R.id.widget_time_current, timePlaceholder)
                views.setTextViewText(R.id.widget_time_total, timePlaceholder)
                views.setProgressBar(R.id.widget_progress, 100, 0, false)
                views.setImageViewResource(R.id.widget_btn_play_pause, R.drawable.ic_widget_play)
                views.setImageViewResource(R.id.widget_artwork, R.drawable.widget_artwork_bg)
                views.setViewVisibility(R.id.widget_artwork_icon, View.VISIBLE)
            }

            val mainIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val mainPendingIntent = PendingIntent.getActivity(
                context,
                0,
                mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_container, mainPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_artwork, mainPendingIntent)

            val playPauseIntent = Intent(context, SonoraWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_PLAY_PAUSE
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_play_pause_container,
                PendingIntent.getBroadcast(
                    context,
                    1,
                    playPauseIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )

            val prevIntent = Intent(context, SonoraWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_SKIP_PREVIOUS
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_prev,
                PendingIntent.getBroadcast(
                    context,
                    2,
                    prevIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )

            val nextIntent = Intent(context, SonoraWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_SKIP_NEXT
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_next,
                PendingIntent.getBroadcast(
                    context,
                    3,
                    nextIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )

            val repeatIntent = Intent(context, SonoraWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_CYCLE_REPEAT
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_repeat,
                PendingIntent.getBroadcast(
                    context,
                    4,
                    repeatIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )

            val shuffleIntent = Intent(context, SonoraWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_TOGGLE_SHUFFLE
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_shuffle,
                PendingIntent.getBroadcast(
                    context,
                    5,
                    shuffleIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun getPrimaryAccentColor(context: Context): Int {
            return try {
                val themePrefs = ThemePreferences.from(context)
                when {
                    themePrefs.dynamicColor.value -> {
                        val isNight = (context.resources.configuration.uiMode and
                                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
                        val darkTheme =
                            themePrefs.pureBlack.value || when (themePrefs.theme.value) {
                                AppTheme.SYSTEM -> isNight
                                AppTheme.LIGHT -> false
                                AppTheme.DARK -> true
                            }
                        val seed = WallpaperManager.getInstance(context)
                            .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                            ?.primaryColor
                            ?.let { Color(it.toArgb()) }
                            ?: Color(0xFFE92B2B)
                        wallpaperPalette(
                            seed,
                            themePrefs.dynamicPalette.value,
                            darkTheme
                        ).primary.toArgb()
                    }

                    themePrefs.accentStyle.value == AccentStyle.GRADIENT -> {
                        when (themePrefs.accentGradient.value) {
                            AccentGradient.SUNSET -> 0xFF667EEA.toInt()
                            AccentGradient.OCEAN -> 0xFF00C6FF.toInt()
                            AccentGradient.AURORA -> 0xFF43E97B.toInt()
                            AccentGradient.PURPLE_HAZE -> 0xFF8E44AD.toInt()
                            AccentGradient.PEACH -> 0xFFFF7E5F.toInt()
                            AccentGradient.EMERALD -> 0xFF11998E.toInt()
                            AccentGradient.CHERRY -> 0xFFFF2D55.toInt()
                            AccentGradient.ROYAL -> 0xFF56CCF2.toInt()
                            AccentGradient.AMBER -> 0xFFFF6EC7.toInt()
                            AccentGradient.MINT -> 0xFF0F2027.toInt()
                            AccentGradient.ROSE -> 0xFFA18CD1.toInt()
                            AccentGradient.INDIGO -> 0xFFFF9966.toInt()
                            AccentGradient.CUSTOM -> themePrefs.customGradientStart.value
                        }
                    }

                    else -> themePrefs.customColor.value.takeIf { it != 0 } ?: 0xFFE92B2B.toInt()
                }
            } catch (_: Exception) {
                0xFFE92B2B.toInt()
            }
        }

        private inline fun withMediaController(
            context: Context,
            crossinline action: (MediaController) -> Unit,
        ) {
            val appContext = context.applicationContext
            val future = MediaController.Builder(
                appContext,
                SessionToken(
                    appContext,
                    ComponentName(appContext, SonoraPlaybackService::class.java)
                ),
            ).buildAsync()
            future.addListener({
                try {
                    val controller = future.get()
                    action(controller)
                    MediaController.releaseFuture(future)
                } catch (_: Exception) {
                }
            }, ContextCompat.getMainExecutor(appContext))
        }

        private fun formatTime(ms: Long): String {
            val totalSeconds = (ms / 1000).coerceAtLeast(0)
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
        }

        private fun loadArtworkBitmap(context: Context, song: Song): Bitmap? {
            val artUriStr = song.albumArtUri
            if (!artUriStr.isNullOrBlank()) {
                try {
                    val uri = artUriStr.toUri()
                    val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                    val original = BitmapFactory.decodeStream(inputStream)
                    inputStream?.close()
                    if (original != null) {
                        return getRoundedCornerBitmap(original, 24f)
                    }
                } catch (_: Exception) {
                }
            }

            if (song.uri.isNotBlank()) {
                try {
                    val artworkLoader = ArtworkLoader(context.applicationContext)
                    val bytes = artworkLoader.extractEmbeddedArtwork(song.uri.toUri())
                    if (bytes != null) {
                        val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (original != null) {
                            return getRoundedCornerBitmap(original, 24f)
                        }
                    }
                } catch (_: Exception) {
                }
            }
            return null
        }

        private fun getRoundedCornerBitmap(bitmap: Bitmap, cornerRadiusDp: Float): Bitmap {
            val width = bitmap.width
            val height = bitmap.height
            val output = createBitmap(width, height)
            val canvas = Canvas(output)
            val paint = Paint().apply { isAntiAlias = true }
            val rect = Rect(0, 0, width, height)
            val rectF = RectF(rect)
            val cornerRadiusPx = cornerRadiusDp * (width.toFloat() / 200f).coerceAtLeast(1f)

            canvas.drawARGB(0, 0, 0, 0)
            canvas.drawRoundRect(rectF, cornerRadiusPx, cornerRadiusPx, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(bitmap, rect, rect, paint)
            return output
        }
    }
}

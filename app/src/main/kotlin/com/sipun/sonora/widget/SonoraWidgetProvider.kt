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
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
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
import com.sipun.sonora.feature.nowplaying.formatPlaybackTime
import com.sipun.sonora.player.ArtworkLoader
import com.sipun.sonora.player.SonoraPlaybackService
import com.sipun.sonora.ui.theme.accentGradientColors
import com.sipun.sonora.ui.theme.wallpaperPalette
import java.io.InputStream
import kotlin.math.min

enum class SonoraWidgetSize { SIZE_4X2, SIZE_4X1, SIZE_2X2 }

open class SonoraWidgetProvider : AppWidgetProvider() {

    protected open val widgetSize: SonoraWidgetSize = SonoraWidgetSize.SIZE_4X2

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId, widgetSize)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        when (action) {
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
                            if (prefs.resumePlayback()) {
                                prefs.lastPlayedPositionMs().coerceAtLeast(0L)
                            } else {
                                0L
                            },
                        )
                        controller.prepare()
                        controller.play()
                    }
                }
                updateAllWidgets(context)
            }

            ACTION_WIDGET_SKIP_NEXT -> withMediaController(context) { controller ->
                if (controller.hasNextMediaItem()) controller.seekToNextMediaItem()
                updateAllWidgets(context)
            }

            ACTION_WIDGET_SKIP_PREVIOUS -> withMediaController(context) { controller ->
                if (controller.currentPosition > 3_000L) controller.seekTo(0L)
                else if (controller.hasPreviousMediaItem()) controller.seekToPreviousMediaItem()
                updateAllWidgets(context)
            }

            ACTION_WIDGET_TOGGLE_SHUFFLE -> withMediaController(context) { controller ->
                controller.shuffleModeEnabled = !controller.shuffleModeEnabled
                updateAllWidgets(context)
            }

            ACTION_WIDGET_CYCLE_REPEAT -> withMediaController(context) { controller ->
                controller.repeatMode = when (controller.repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
                updateAllWidgets(context)
            }

            ACTION_WIDGET_TOGGLE_FAVORITE -> {
                val prefs = SonoraPreferences(context)
                prefs.lastPlayed()?.let { song ->
                    prefs.toggleFavorite(song.id)
                }
                updateAllWidgets(context)
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_PLAY_PAUSE = "com.sipun.sonora.ACTION_WIDGET_PLAY_PAUSE"
        const val ACTION_WIDGET_SKIP_NEXT = "com.sipun.sonora.ACTION_WIDGET_SKIP_NEXT"
        const val ACTION_WIDGET_SKIP_PREVIOUS = "com.sipun.sonora.ACTION_WIDGET_SKIP_PREVIOUS"
        const val ACTION_WIDGET_TOGGLE_SHUFFLE = "com.sipun.sonora.ACTION_WIDGET_TOGGLE_SHUFFLE"
        const val ACTION_WIDGET_CYCLE_REPEAT = "com.sipun.sonora.ACTION_WIDGET_CYCLE_REPEAT"
        const val ACTION_WIDGET_TOGGLE_FAVORITE = "com.sipun.sonora.ACTION_WIDGET_TOGGLE_FAVORITE"

        private const val MAX_WIDGET_ARTWORK_PX = 256
        private const val FAVORITE_ACTIVE_COLOR = 0xFFFF375F.toInt()

        @Volatile
        private var lastRawKey: String? = null
        @Volatile
        private var lastRawBitmap: Bitmap? = null

        internal fun formatWidgetSubtitle(artist: String, album: String): String =
            if (artist.isNotBlank() && album.isNotBlank()) {
                "$artist • $album"
            } else {
                artist.ifBlank { album }
            }

        internal fun calculateWidgetProgress(positionMs: Long, durationMs: Long): Int =
            if (durationMs > 0L) {
                ((positionMs.toFloat() / durationMs.toFloat()) * 100f).toInt().coerceIn(0, 100)
            } else {
                0
            }

        internal fun calculateTideWidthPx(progressPercent: Int, widthPx: Int): Float =
            (progressPercent.coerceIn(0, 100) / 100f) * widthPx.coerceAtLeast(0)

        internal fun resolveOnAccentColor(accentColor: Int): Int =
            if (Color(accentColor).luminance() > 0.55f) 0xFF0F172A.toInt() else 0xFFFFFFFF.toInt()

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val providers = listOf(
                SonoraWidgetProvider::class.java to SonoraWidgetSize.SIZE_4X2,
                SonoraWidget4x1Provider::class.java to SonoraWidgetSize.SIZE_4X1,
                SonoraWidget2x2Provider::class.java to SonoraWidgetSize.SIZE_2X2,
            )
            for ((providerClass, size) in providers) {
                val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
                for (id in ids) {
                    updateWidget(context, manager, id, size)
                }
            }
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            size: SonoraWidgetSize = SonoraWidgetSize.SIZE_4X2,
        ) {
            val layoutRes = when (size) {
                SonoraWidgetSize.SIZE_4X2 -> R.layout.widget_sonora_4x2
                SonoraWidgetSize.SIZE_4X1 -> R.layout.widget_sonora_4x1
                SonoraWidgetSize.SIZE_2X2 -> R.layout.widget_sonora_2x2
            }
            val views = RemoteViews(context.packageName, layoutRes)
            val preferences = SonoraPreferences(context)
            val accentColor = getPrimaryAccentColor(context)
            val onAccentColor = resolveOnAccentColor(accentColor)
            val isDark = isDarkSystemMode(context)
            val song = preferences.lastPlayed()
            val isPlaying = preferences.isPlaying()
            val shuffleEnabled = preferences.shuffleEnabled()
            val repeatMode = preferences.repeatMode()
            val positionMs = preferences.lastPlayedPositionMs()
            val durationMs = preferences.lastPlayedDurationMs()
            val progress = calculateWidgetProgress(positionMs, durationMs)
            val isFavorite = song != null && preferences.favoriteIds().contains(song.id)

            val onSurfaceColor = ContextCompat.getColor(context, R.color.widget_m3_on_surface)
            val variantColor = ContextCompat.getColor(context, R.color.widget_m3_on_surface_variant)
            val rawArtwork = song?.let { loadRawArtworkBitmap(context, it) }

            views.setInt(R.id.widget_btn_play_pause_bg, "setColorFilter", accentColor)
            views.setInt(R.id.widget_btn_play_pause, "setColorFilter", onAccentColor)
            views.setImageViewResource(
                R.id.widget_btn_play_pause,
                if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            )

            val title = song?.title ?: context.getString(R.string.widget_default_title)
            val subtitle = if (song != null) {
                when (size) {
                    SonoraWidgetSize.SIZE_4X2 -> formatWidgetSubtitle(song.artist, song.album)
                    else -> song.artist.ifBlank { song.album }
                }
            } else {
                context.getString(R.string.widget_default_subtitle)
            }
            views.setTextViewText(R.id.widget_song_title, title)
            views.setTextViewText(R.id.widget_song_artist, subtitle)

            when (size) {
                SonoraWidgetSize.SIZE_4X2 -> {
                    val backdrop = rawArtwork?.let {
                        renderArtworkGlassBackdrop(
                            source = it,
                            width = 440,
                            height = 220,
                            cornerRadiusPx = 42f,
                            darkTheme = isDark,
                            accentColor = accentColor,
                            tideProgressPercent = 0,
                        )
                    }
                    if (backdrop != null) {
                        views.setImageViewBitmap(R.id.widget_backdrop_image, backdrop)
                    } else {
                        views.setImageViewResource(
                            R.id.widget_backdrop_image,
                            R.drawable.widget_m3_container_bg,
                        )
                    }
                    bindThumbnail(views, rawArtwork, circular = false, cornerRatio = 0.28f)
                    views.setInt(R.id.widget_artwork_icon, "setColorFilter", variantColor)
                    views.setInt(R.id.widget_btn_prev, "setColorFilter", onSurfaceColor)
                    views.setInt(R.id.widget_btn_next, "setColorFilter", onSurfaceColor)
                    views.setInt(
                        R.id.widget_btn_shuffle,
                        "setColorFilter",
                        if (shuffleEnabled) accentColor else variantColor,
                    )
                    views.setInt(
                        R.id.widget_btn_repeat,
                        "setColorFilter",
                        if (repeatMode > 0) accentColor else variantColor,
                    )
                    views.setImageViewResource(
                        R.id.widget_btn_repeat,
                        if (repeatMode == 2) R.drawable.ic_widget_repeat_one else R.drawable.ic_widget_repeat,
                    )
                    views.setImageViewResource(
                        R.id.widget_btn_favorite,
                        if (isFavorite) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart_outline,
                    )
                    views.setInt(
                        R.id.widget_btn_favorite,
                        "setColorFilter",
                        if (isFavorite) FAVORITE_ACTIVE_COLOR else variantColor,
                    )
                    val timePlaceholder = context.getString(R.string.widget_time_placeholder)
                    views.setTextViewText(
                        R.id.widget_time_current,
                        if (song != null) formatPlaybackTime(positionMs) else timePlaceholder,
                    )
                    views.setTextViewText(
                        R.id.widget_time_total,
                        if (song != null) formatPlaybackTime(durationMs) else timePlaceholder,
                    )
                    bindProgressBar(views, progress, accentColor)
                    views.setOnClickPendingIntent(
                        R.id.widget_btn_shuffle,
                        broadcastPendingIntent(context, ACTION_WIDGET_TOGGLE_SHUFFLE, 5),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_btn_repeat,
                        broadcastPendingIntent(context, ACTION_WIDGET_CYCLE_REPEAT, 4),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_btn_favorite,
                        broadcastPendingIntent(context, ACTION_WIDGET_TOGGLE_FAVORITE, 6),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_btn_prev,
                        broadcastPendingIntent(context, ACTION_WIDGET_SKIP_PREVIOUS, 2),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_btn_next,
                        broadcastPendingIntent(context, ACTION_WIDGET_SKIP_NEXT, 3),
                    )
                }

                SonoraWidgetSize.SIZE_4X1 -> {
                    if (rawArtwork != null || progress > 0) {
                        val backdrop = renderArtworkGlassBackdrop(
                            source = rawArtwork,
                            width = 440,
                            height = 96,
                            cornerRadiusPx = 48f,
                            darkTheme = isDark,
                            accentColor = accentColor,
                            tideProgressPercent = progress,
                        )
                        views.setImageViewBitmap(R.id.widget_backdrop_image, backdrop)
                    } else {
                        views.setImageViewResource(
                            R.id.widget_backdrop_image,
                            R.drawable.widget_glass_pill_bg,
                        )
                    }
                    bindThumbnail(views, rawArtwork, circular = true, cornerRatio = 0.5f)
                    views.setInt(R.id.widget_artwork_icon, "setColorFilter", variantColor)
                    views.setInt(R.id.widget_btn_prev, "setColorFilter", onSurfaceColor)
                    views.setInt(R.id.widget_btn_next, "setColorFilter", onSurfaceColor)
                    views.setOnClickPendingIntent(
                        R.id.widget_btn_prev,
                        broadcastPendingIntent(context, ACTION_WIDGET_SKIP_PREVIOUS, 2),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_btn_next,
                        broadcastPendingIntent(context, ACTION_WIDGET_SKIP_NEXT, 3),
                    )
                }

                SonoraWidgetSize.SIZE_2X2 -> {
                    val hasHeroArt = rawArtwork != null
                    if (hasHeroArt) {
                        views.setImageViewBitmap(
                            R.id.widget_backdrop_image,
                            renderFullBleedArtBackdrop(rawArtwork, size = 240, cornerRadiusPx = 42f),
                        )
                        views.setViewVisibility(R.id.widget_artwork_icon, View.GONE)
                        views.setTextColor(R.id.widget_song_title, AndroidColor.WHITE)
                        views.setTextColor(R.id.widget_song_artist, 0xCCFFFFFF.toInt())
                    } else {
                        views.setImageViewResource(
                            R.id.widget_backdrop_image,
                            R.drawable.widget_m3_container_bg,
                        )
                        views.setViewVisibility(R.id.widget_artwork_icon, View.VISIBLE)
                        views.setInt(R.id.widget_artwork_icon, "setColorFilter", variantColor)
                        views.setTextColor(R.id.widget_song_title, onSurfaceColor)
                        views.setTextColor(R.id.widget_song_artist, variantColor)
                    }
                    bindProgressBar(views, progress, accentColor)
                }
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
            views.setOnClickPendingIntent(
                R.id.widget_btn_play_pause_container,
                broadcastPendingIntent(context, ACTION_WIDGET_PLAY_PAUSE, 1),
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun bindThumbnail(
            views: RemoteViews,
            rawArtwork: Bitmap?,
            circular: Boolean,
            cornerRatio: Float,
        ) {
            if (rawArtwork != null) {
                views.setImageViewBitmap(
                    R.id.widget_artwork,
                    createRoundedBitmap(rawArtwork, if (circular) 0.5f else cornerRatio),
                )
                views.setViewVisibility(R.id.widget_artwork_icon, View.GONE)
            } else {
                views.setImageViewResource(
                    R.id.widget_artwork,
                    if (circular) R.drawable.widget_glass_circle_bg else R.drawable.widget_artwork_bg,
                )
                views.setViewVisibility(R.id.widget_artwork_icon, View.VISIBLE)
            }
        }

        private fun bindProgressBar(views: RemoteViews, progress: Int, accentColor: Int) {
            views.setProgressBar(R.id.widget_progress, 100, progress, false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(
                    R.id.widget_progress,
                    "setProgressTintList",
                    ColorStateList.valueOf(accentColor),
                )
            }
        }

        private fun broadcastPendingIntent(
            context: Context,
            action: String,
            requestCode: Int,
        ): PendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, SonoraWidgetProvider::class.java).apply { this.action = action },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        private fun isDarkSystemMode(context: Context): Boolean =
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES

        private fun getPrimaryAccentColor(context: Context): Int {
            return try {
                val themePrefs = ThemePreferences.from(context)
                when {
                    themePrefs.dynamicColor.value -> {
                        val darkTheme = themePrefs.pureBlack.value || when (themePrefs.theme.value) {
                            AppTheme.SYSTEM -> isDarkSystemMode(context)
                            AppTheme.LIGHT -> false
                            AppTheme.DARK -> true
                        }
                        val seed = WallpaperManager.getInstance(context)
                            .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                            ?.primaryColor
                            ?.let { Color(it.toArgb()) }
                            ?: Color(0xFF2196F3)
                        wallpaperPalette(seed, themePrefs.dynamicPalette.value, darkTheme)
                            .primary.toArgb()
                    }

                    themePrefs.accentStyle.value == AccentStyle.GRADIENT -> {
                        if (themePrefs.accentGradient.value == AccentGradient.CUSTOM) {
                            themePrefs.customGradientStart.value
                        } else {
                            accentGradientColors(themePrefs.accentGradient.value).first().toArgb()
                        }
                    }

                    else -> themePrefs.customColor.value.takeIf { it != 0 } ?: 0xFF2196F3.toInt()
                }
            } catch (_: Exception) {
                0xFF2196F3.toInt()
            }
        }

        private fun SonoraWidgetProvider.withMediaController(
            context: Context,
            action: (MediaController) -> Unit,
        ) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            val future = MediaController.Builder(
                appContext,
                SessionToken(appContext, ComponentName(appContext, SonoraPlaybackService::class.java)),
            ).buildAsync()
            future.addListener({
                try {
                    action(future.get())
                } catch (_: Exception) {
                } finally {
                    MediaController.releaseFuture(future)
                    pendingResult.finish()
                }
            }, ContextCompat.getMainExecutor(appContext))
        }

        private fun loadRawArtworkBitmap(context: Context, song: Song): Bitmap? {
            val key = "${song.id}|${song.albumArtUri}|${song.uri}"
            if (lastRawKey == key) {
                lastRawBitmap?.takeUnless { it.isRecycled }?.let { return it }
            }
            val decoded = decodeSampledArtwork(context, song)
            lastRawKey = key
            lastRawBitmap = decoded
            return decoded
        }

        private fun decodeSampledArtwork(context: Context, song: Song): Bitmap? {
            val artUriStr = song.albumArtUri
            if (!artUriStr.isNullOrBlank()) {
                try {
                    val uri = artUriStr.toUri()
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, bounds)
                    }
                    if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                        val options = BitmapFactory.Options().apply {
                            inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight)
                        }
                        context.contentResolver.openInputStream(uri)?.use { stream: InputStream ->
                            BitmapFactory.decodeStream(stream, null, options)
                        }?.let { return it }
                    }
                } catch (_: Exception) {
                }
            }
            if (song.uri.isNotBlank()) {
                try {
                    val bytes = ArtworkLoader(context.applicationContext)
                        .extractEmbeddedArtwork(song.uri.toUri())
                    if (bytes != null) {
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                        if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                            val options = BitmapFactory.Options().apply {
                                inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight)
                            }
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                                ?.let { return it }
                        }
                    }
                } catch (_: Exception) {
                }
            }
            return null
        }

        private fun calculateSampleSize(width: Int, height: Int): Int {
            var sampleSize = 1
            while (width / sampleSize > MAX_WIDGET_ARTWORK_PX || height / sampleSize > MAX_WIDGET_ARTWORK_PX) {
                sampleSize *= 2
            }
            return sampleSize
        }

        private fun createRoundedBitmap(bitmap: Bitmap, cornerRatio: Float): Bitmap {
            val size = min(bitmap.width, bitmap.height)
            val left = (bitmap.width - size) / 2
            val top = (bitmap.height - size) / 2
            val output = createBitmap(size, size)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val rectF = RectF(0f, 0f, size.toFloat(), size.toFloat())
            val radius = size * cornerRatio
            canvas.drawRoundRect(rectF, radius, radius, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(bitmap, Rect(left, top, left + size, top + size), Rect(0, 0, size, size), paint)
            return output
        }

        private fun renderArtworkGlassBackdrop(
            source: Bitmap?,
            width: Int,
            height: Int,
            cornerRadiusPx: Float,
            darkTheme: Boolean,
            accentColor: Int,
            tideProgressPercent: Int,
        ): Bitmap {
            val composed = createBitmap(width, height)
            val canvas = Canvas(composed)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val bounds = RectF(0f, 0f, width.toFloat(), height.toFloat())

            if (source != null) {
                val tiny = source.scale(6, 6, filter = true)
                val blurred = tiny.scale(width, height, filter = true)
                canvas.drawBitmap(blurred, 0f, 0f, paint)
                tiny.recycle()
                blurred.recycle()
                paint.color = if (darkTheme) 0xA810131C.toInt() else 0xC4FFFFFF.toInt()
                canvas.drawRect(bounds, paint)
            } else {
                paint.shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    if (darkTheme) 0xCC222733.toInt() else 0xD9FFFFFF.toInt(),
                    if (darkTheme) 0xB8101218.toInt() else 0xBFF1F5F9.toInt(),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(bounds, paint)
                paint.shader = null
            }

            if (tideProgressPercent > 0) {
                val tideX = calculateTideWidthPx(tideProgressPercent, width)
                paint.color = ColorUtils.setAlphaComponent(accentColor, if (darkTheme) 56 else 44)
                canvas.drawRect(0f, 0f, tideX, height.toFloat(), paint)
                paint.color = ColorUtils.setAlphaComponent(accentColor, if (darkTheme) 128 else 96)
                canvas.drawRect((tideX - 2f).coerceAtLeast(0f), 0f, tideX, height.toFloat(), paint)
            }

            val output = createBitmap(width, height)
            val outCanvas = Canvas(output)
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            outCanvas.drawRoundRect(bounds, cornerRadiusPx, cornerRadiusPx, maskPaint)
            maskPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            outCanvas.drawBitmap(composed, 0f, 0f, maskPaint)
            composed.recycle()

            drawSpecularBorder(outCanvas, bounds, cornerRadiusPx, darkTheme)
            return output
        }

        private fun renderFullBleedArtBackdrop(
            source: Bitmap,
            size: Int,
            cornerRadiusPx: Float,
        ): Bitmap {
            val squared = createBitmap(size, size)
            val sqCanvas = Canvas(squared)
            val side = min(source.width, source.height)
            val left = (source.width - side) / 2
            val top = (source.height - side) / 2
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            sqCanvas.drawBitmap(
                source,
                Rect(left, top, left + side, top + side),
                Rect(0, 0, size, size),
                paint,
            )
            paint.shader = LinearGradient(
                0f, 0f, 0f, size.toFloat(),
                intArrayOf(0x18000000, 0x26000000, 0xBD000000.toInt()),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
            sqCanvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)

            val output = createBitmap(size, size)
            val outCanvas = Canvas(output)
            val bounds = RectF(0f, 0f, size.toFloat(), size.toFloat())
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            outCanvas.drawRoundRect(bounds, cornerRadiusPx, cornerRadiusPx, maskPaint)
            maskPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            outCanvas.drawBitmap(squared, 0f, 0f, maskPaint)
            squared.recycle()

            drawSpecularBorder(outCanvas, bounds, cornerRadiusPx, darkTheme = true)
            return output
        }

        private fun drawSpecularBorder(
            canvas: Canvas,
            bounds: RectF,
            cornerRadiusPx: Float,
            darkTheme: Boolean,
        ) {
            val stroke = 2f
            val inset = stroke / 2f
            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                shader = LinearGradient(
                    0f, 0f, bounds.width(), bounds.height(),
                    if (darkTheme) 0x6BFFFFFF else 0xF0FFFFFF.toInt(),
                    if (darkTheme) 0x1AFFFFFF else 0x44FFFFFF,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRoundRect(
                RectF(inset, inset, bounds.width() - inset, bounds.height() - inset),
                cornerRadiusPx - inset,
                cornerRadiusPx - inset,
                rimPaint,
            )
        }
    }
}

class SonoraWidget4x1Provider : SonoraWidgetProvider() {
    override val widgetSize: SonoraWidgetSize = SonoraWidgetSize.SIZE_4X1
}

class SonoraWidget2x2Provider : SonoraWidgetProvider() {
    override val widgetSize: SonoraWidgetSize = SonoraWidgetSize.SIZE_2X2
}

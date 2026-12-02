package com.sipun.sonora.core.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.ProgressStyle
import androidx.core.content.ContextCompat
import com.sipun.sonora.MainActivity
import com.sipun.sonora.R
import java.io.File

object UpdateNotificationHelper {
    private const val CHANNEL_ID = "app_updates"
    private const val AVAILABLE_ID = 2001
    private const val DOWNLOAD_ID = 2002
    private const val READY_ID = 2003

    fun createChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.update_notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.update_notification_channel_description)
                setShowBadge(true)
            }
        )
    }

    fun showUpdateAvailable(context: Context, update: AppUpdate) {
        if (!canNotify(context)) return
        createChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            action = UpdateManager.ACTION_SHOW_UPDATE
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            AVAILABLE_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.sonora_launcher_monochrome)
            .setContentTitle(context.getString(R.string.update_notification_available_title))
            .setContentText(
                context.getString(
                    R.string.update_notification_available_message,
                    update.version
                )
            )
            .addAction(
                R.drawable.sonora_launcher_monochrome,
                context.getString(R.string.update_whats_new),
                pendingIntent
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
            .also {
                context.getSystemService(NotificationManager::class.java)
                    .notify(AVAILABLE_ID, it)
            }
    }

    fun showDownloadProgress(
        context: Context,
        fileName: String,
        downloadedBytes: Long,
        totalBytes: Long,
        percent: Int
    ) {
        if (!canNotify(context)) return
        createChannel(context)
        val subText = if (totalBytes > 0) {
            context.getString(
                R.string.update_download_bytes_ratio,
                formatBytes(context, downloadedBytes),
                formatBytes(context, totalBytes)
            )
        } else {
            formatBytes(context, downloadedBytes)
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.sonora_launcher_monochrome)
            .setContentTitle(context.getString(R.string.update_downloading_title))
            .setContentText(
                context.getString(
                    R.string.update_notification_download_progress,
                    fileName,
                    percent
                )
            )
            .setSubText(subText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setRequestPromotedOngoing(Build.VERSION.SDK_INT >= 36)

        if (Build.VERSION.SDK_INT >= 36) {
            builder.setStyle(
                ProgressStyle()
                    .setProgress(percent.coerceIn(0, 100))
                    .setStyledByProgress(true)
            )
        } else {
            builder.setProgress(100, percent.coerceIn(0, 100), totalBytes <= 0)
        }

        context.getSystemService(NotificationManager::class.java)
            .notify(DOWNLOAD_ID, builder.build())
    }

    fun showUpdateReady(context: Context, tag: String, apk: File) {
        if (!canNotify(context)) return
        createChannel(context)
        context.getSystemService(NotificationManager::class.java).cancel(DOWNLOAD_ID)
        val intent = Intent(context, MainActivity::class.java).apply {
            action = UpdateManager.ACTION_INSTALL_UPDATE
            putExtra("update_tag", tag)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            READY_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.sonora_launcher_monochrome)
            .setContentTitle(context.getString(R.string.update_notification_ready_title))
            .setContentText(context.getString(R.string.update_notification_ready_message))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
            .also {
                context.getSystemService(NotificationManager::class.java)
                    .notify(READY_ID, it)
            }
    }

    fun showDownloadFailed(context: Context) {
        if (!canNotify(context)) return
        createChannel(context)
        context.getSystemService(NotificationManager::class.java).cancel(DOWNLOAD_ID)
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.sonora_launcher_monochrome)
            .setContentTitle(context.getString(R.string.update_notification_failed_title))
            .setContentText(context.getString(R.string.update_notification_failed_message))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .build()
            .also {
                context.getSystemService(NotificationManager::class.java)
                    .notify(READY_ID, it)
            }
    }

    private fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

    private fun formatBytes(context: Context, value: Long): String {
        if (value < 1024L) return context.getString(R.string.update_size_bytes, value)
        val unitResIds = intArrayOf(
            R.string.update_size_kb,
            R.string.update_size_mb,
            R.string.update_size_gb
        )
        var size = value / 1024.0
        var unit = 0
        while (size >= 1024.0 && unit < unitResIds.lastIndex) {
            size /= 1024.0
            unit++
        }
        return context.getString(unitResIds[unit], size)
    }
}

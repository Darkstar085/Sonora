package com.sipun.sonora.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sipun.sonora.R
import com.sipun.sonora.core.update.AppUpdate
import com.sipun.sonora.core.update.DownloadProgress
import com.sipun.sonora.ui.theme.ConcentricPillButton
import com.sipun.sonora.ui.theme.PillVariant
import com.sipun.sonora.ui.theme.SonoraGlassDialogOverlay
import com.sipun.sonora.ui.theme.accentGradientTint
import com.sipun.sonora.ui.theme.rememberAlphaHairlineColor
import com.sipun.sonora.ui.theme.rememberGlassInnerColor

@Composable
fun UpdateDialog(
    update: AppUpdate,
    appIcon: ImageBitmap,
    isDownloaded: Boolean = false,
    isDownloading: Boolean = false,
    onDownload: () -> Unit,
    onInstall: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val cardShape = RoundedCornerShape(18.dp)
    SonoraGlassDialogOverlay(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                bitmap = appIcon,
                contentDescription = stringResource(R.string.brand_name),
                modifier = Modifier.size(62.dp),
            )
            Text(
                stringResource(
                    if (isDownloaded) R.string.update_ready_title else R.string.update_available_title
                ),
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                stringResource(R.string.update_available_message, update.version),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(rememberGlassInnerColor(), cardShape)
                    .border(0.85.dp, rememberAlphaHairlineColor(), cardShape)
                    .padding(horizontal = 15.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UpdateInfoRow(
                    Icons.Default.NewReleases,
                    stringResource(R.string.update_info_version),
                    update.version,
                )
                UpdateInfoRow(
                    Icons.Default.Inventory2,
                    stringResource(R.string.update_info_size),
                    formatSize(update.size),
                )
                update.releaseDate?.let {
                    UpdateInfoRow(
                        Icons.Default.CalendarToday,
                        stringResource(R.string.update_info_released),
                        it,
                    )
                }
            }
            if (update.notes.isNotBlank()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        stringResource(R.string.update_whats_new),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 132.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        update.notes.lineSequence()
                            .filter { it.isNotBlank() }
                            .forEach { note ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "•",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        note,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                    }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ConcentricPillButton(
                    onClick = onDismiss,
                    variant = PillVariant.Neutral,
                    modifier = Modifier.weight(0.9f),
                ) {
                    Text(
                        stringResource(R.string.action_later),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                ConcentricPillButton(
                    onClick = if (isDownloaded) onInstall else onDownload,
                    enabled = !isDownloading,
                    variant = PillVariant.Primary,
                    modifier = Modifier.weight(1.25f),
                ) {
                    Icon(
                        Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        stringResource(
                            when {
                                isDownloaded -> R.string.update_action_install
                                isDownloading -> R.string.update_action_downloading
                                else -> R.string.update_action_download
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
fun DownloadProgressDialog(
    update: AppUpdate,
    appIcon: ImageBitmap,
    progress: DownloadProgress,
    onCancel: () -> Unit,
) {
    SonoraGlassDialogOverlay(
        onDismiss = {},
        dismissOnBackdropClick = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                bitmap = appIcon,
                contentDescription = stringResource(R.string.brand_name),
                modifier = Modifier.size(62.dp),
            )
            Text(
                stringResource(R.string.update_downloading_title),
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                stringResource(R.string.update_brand_version, update.version),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
            )
            LinearProgressIndicator(
                progress = { (progress.percent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    stringResource(
                        R.string.update_download_bytes_ratio,
                        formatSize(progress.downloadedBytes),
                        formatSize(if (progress.totalBytes > 0L) progress.totalBytes else update.size),
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
                Text(
                    stringResource(R.string.update_download_percent, progress.percent),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            ConcentricPillButton(
                onClick = onCancel,
                variant = PillVariant.Neutral,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            ) {
                Text(
                    stringResource(R.string.action_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun UpdateInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(
            icon,
            null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(18.dp)
                .accentGradientTint()
        )
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun formatSize(bytes: Long): String = when {
    bytes <= 0L -> stringResource(R.string.placeholder_dash)
    bytes < 1024L * 1024L -> stringResource(R.string.update_size_kb_rounded, bytes / 1024f)
    else -> stringResource(R.string.update_size_mb, bytes / (1024f * 1024f))
}

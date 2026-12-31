package com.sipun.sonora.ui.update

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sipun.sonora.BuildConfig
import com.sipun.sonora.R
import com.sipun.sonora.core.update.AppUpdate
import com.sipun.sonora.core.update.DownloadProgress
import com.sipun.sonora.core.update.UpdateInstaller
import com.sipun.sonora.core.update.UpdateManager
import com.sipun.sonora.ui.components.DownloadProgressDialog
import com.sipun.sonora.ui.components.UpdateDialog
import com.sipun.sonora.ui.theme.ConcentricPillButton
import com.sipun.sonora.ui.theme.PillVariant
import com.sipun.sonora.ui.theme.SonoraGlassDialogOverlay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun UpdateContent(
    checkRequested: Boolean,
    onCheckRequestConsumed: () -> Unit,
    onRequestCheck: () -> Unit,
    notificationRequested: Boolean,
    onNotificationRequestConsumed: () -> Unit,
    appIcon: ImageBitmap,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val installer = remember { UpdateInstaller(context.applicationContext) }
    val updateDownloadFailedMessage = stringResource(R.string.update_download_failed)
    val updateFileMissingMessage = stringResource(R.string.update_file_missing)
    val updatePermissionRequiredMessage = stringResource(R.string.update_permission_required)
    val updateInstallFailedMessage = stringResource(R.string.update_install_failed)
    var pendingUpdate by remember { mutableStateOf<AppUpdate?>(null) }
    var downloadedUpdate by remember { mutableStateOf<AppUpdate?>(null) }
    var dismissedUpdateTag by remember { mutableStateOf<String?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<DownloadProgress?>(null) }
    var showNoUpdate by remember { mutableStateOf(false) }
    var checkingForUpdate by remember { mutableStateOf(false) }
    var updateCheckFailed by remember { mutableStateOf(false) }
    var updateCheckError by remember { mutableStateOf<String?>(null) }

    fun triggerInstall() {
        when (installer.installDownloadedUpdate()) {
            UpdateInstaller.Result.Success ->
                UpdateManager.setAwaitingInstallPermission(context, false)

            UpdateInstaller.Result.FileMissing -> {
                UpdateManager.setAwaitingInstallPermission(context, false)
                downloadedUpdate = null
                Toast.makeText(context, updateFileMissingMessage, Toast.LENGTH_LONG).show()
            }

            UpdateInstaller.Result.PermissionRequired -> {
                UpdateManager.setAwaitingInstallPermission(context, true)
                Toast.makeText(
                    context,
                    updatePermissionRequiredMessage,
                    Toast.LENGTH_LONG,
                ).show()
                installer.openInstallPermissionSettings()
            }

            UpdateInstaller.Result.Failed -> {
                UpdateManager.setAwaitingInstallPermission(context, false)
                Toast.makeText(context, updateInstallFailedMessage, Toast.LENGTH_LONG).show()
            }
        }
    }

    suspend fun syncPendingAndAutoCheck(forceShow: Boolean = false) {
        data class LocalUpdateState(
            val stored: AppUpdate?,
            val downloaded: AppUpdate?,
            val activeProgress: DownloadProgress?,
            val awaitingPermission: Boolean,
        )
        val local = withContext(Dispatchers.IO) {
            UpdateManager.cleanupObsoleteFiles(context)
            val stored = UpdateManager.getPendingUpdate(context)
            val downloaded = stored?.let { UpdateManager.getDownloadedUpdate(context) }
            val activeProgress = stored?.let {
                UpdateManager.getDownloadProgress(context, it.tag)
            }?.takeIf { !it.isFinished && !it.isFailed }
            LocalUpdateState(
                stored = stored,
                downloaded = downloaded,
                activeProgress = activeProgress,
                awaitingPermission = UpdateManager.isAwaitingInstallPermission(context),
            )
        }
        val stored = local.stored
        val downloaded = local.downloaded
        val activeProgress = local.activeProgress
        val awaitingPermission = local.awaitingPermission

        if (stored != null && (forceShow || awaitingPermission || dismissedUpdateTag != stored.tag)) {
            pendingUpdate = stored
            downloadedUpdate = downloaded
            if (activeProgress != null) {
                progress = activeProgress
                downloading = true
            }
        }

        if (awaitingPermission && context.packageManager.canRequestPackageInstalls()) {
            UpdateManager.setAwaitingInstallPermission(context, false)
            if (downloaded != null) {
                dismissedUpdateTag = null
                pendingUpdate = stored
                downloadedUpdate = downloaded
                triggerInstall()
                return
            }
        }

        if (downloading || checkingForUpdate || !UpdateManager.shouldAutoCheck(context)) return
        UpdateManager.markAutoChecked(context)
        try {
            val latest = withContext(Dispatchers.IO) {
                UpdateManager.findLatestUpdate(context)
            }
            if (latest != null) {
                val ready = withContext(Dispatchers.IO) {
                    UpdateManager.savePendingUpdate(context, latest)
                    UpdateManager.cleanupObsoleteFiles(context)
                    UpdateManager.getDownloadedUpdate(context)
                }
                if (forceShow || dismissedUpdateTag != latest.tag) {
                    pendingUpdate = latest
                    downloadedUpdate = ready
                }
            } else {
                withContext(Dispatchers.IO) {
                    UpdateManager.clearPendingUpdate(context)
                    UpdateManager.cleanupObsoleteFiles(context)
                }
                pendingUpdate = null
                downloadedUpdate = null
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(Unit) {
        UpdateManager.enqueuePeriodicCheck(context)
        syncPendingAndAutoCheck()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { syncPendingAndAutoCheck() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(checkRequested) {
        if (!checkRequested) return@LaunchedEffect
        checkingForUpdate = true
        updateCheckFailed = false
        updateCheckError = null
        showNoUpdate = false
        try {
            UpdateManager.markAutoChecked(context)
            val latest = withContext(Dispatchers.IO) {
                UpdateManager.findLatestUpdate(context)
            }
            if (latest != null) {
                dismissedUpdateTag = null
                UpdateManager.savePendingUpdate(context, latest)
                pendingUpdate = latest
                downloadedUpdate = withContext(Dispatchers.IO) {
                    UpdateManager.cleanupObsoleteFiles(context)
                    UpdateManager.getDownloadedUpdate(context)
                }
            } else {
                withContext(Dispatchers.IO) {
                    UpdateManager.clearPendingUpdate(context)
                    UpdateManager.cleanupObsoleteFiles(context)
                }
                pendingUpdate = null
                downloadedUpdate = null
                showNoUpdate = true
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e("UpdateContent", "Update check failed", exception)
            updateCheckError = exception.message ?: exception.javaClass.simpleName
            updateCheckFailed = true
        } finally {
            checkingForUpdate = false
            onCheckRequestConsumed()
        }
    }

    LaunchedEffect(notificationRequested) {
        if (!notificationRequested) return@LaunchedEffect
        onNotificationRequestConsumed()
        dismissedUpdateTag = null
        syncPendingAndAutoCheck(forceShow = true)
    }

    LaunchedEffect(pendingUpdate?.tag, downloading) {
        val update = pendingUpdate ?: return@LaunchedEffect
        if (!downloading) return@LaunchedEffect
        UpdateManager.observeDownloadProgress(context, update.tag).collect { status ->
            if (status == null) return@collect
            progress = status
            if (status.isFinished) {
                downloadedUpdate = withContext(Dispatchers.IO) {
                    UpdateManager.getDownloadedUpdate(context)
                }
                downloading = false
                progress = null
            } else if (status.isFailed) {
                downloading = false
                progress = null
                Toast.makeText(
                    context,
                    updateDownloadFailedMessage,
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    pendingUpdate?.let { update ->
        val currentProgress = progress
        if (downloading && currentProgress != null) {
            DownloadProgressDialog(
                update = update,
                appIcon = appIcon,
                progress = currentProgress,
                onCancel = {
                    UpdateManager.cancelDownload(context, update.tag)
                    downloading = false
                    progress = null
                },
            )
        } else {
            UpdateDialog(
                update = update,
                appIcon = appIcon,
                isDownloaded = downloadedUpdate?.tag == update.tag,
                isDownloading = downloading,
                onDownload = {
                    downloading = true
                    UpdateManager.enqueueDownload(context, update)
                },
                onInstall = { triggerInstall() },
                onDismiss = {
                    dismissedUpdateTag = update.tag
                    pendingUpdate = null
                    downloading = false
                    progress = null
                },
            )
        }
    }

    if (checkingForUpdate) {
        SonoraGlassDialogOverlay(
            onDismiss = {},
            dismissOnBackdropClick = false,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    stringResource(R.string.update_checking),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.5.dp,
                    )
                    Text(
                        stringResource(R.string.update_checking_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (updateCheckFailed) {
        SonoraGlassDialogOverlay(
            onDismiss = {
                updateCheckFailed = false
                updateCheckError = null
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.update_check_failed),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    stringResource(R.string.update_check_failed_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!updateCheckError.isNullOrBlank()) {
                    Text(
                        updateCheckError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ConcentricPillButton(
                        onClick = {
                            updateCheckFailed = false
                            updateCheckError = null
                        },
                        variant = PillVariant.Neutral,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            stringResource(R.string.action_close),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    ConcentricPillButton(
                        onClick = {
                            updateCheckFailed = false
                            updateCheckError = null
                            onRequestCheck()
                        },
                        variant = PillVariant.Primary,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            stringResource(R.string.action_try_again),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }

    if (showNoUpdate) {
        SonoraGlassDialogOverlay(onDismiss = { showNoUpdate = false }) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Image(
                    bitmap = appIcon,
                    contentDescription = stringResource(R.string.brand_name),
                    modifier = Modifier.size(64.dp),
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        stringResource(R.string.update_up_to_date),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        stringResource(
                            R.string.update_latest_message,
                            BuildConfig.VERSION_NAME
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ConcentricPillButton(
                    onClick = { showNoUpdate = false },
                    variant = PillVariant.Tonal,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(R.string.action_ok),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

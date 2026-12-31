package com.sipun.sonora

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import com.sipun.sonora.core.update.UpdateInstaller
import com.sipun.sonora.core.update.UpdateManager
import com.sipun.sonora.core.update.UpdateNotificationHelper
import com.sipun.sonora.data.media.AndroidMusicRepository
import com.sipun.sonora.data.preferences.OnboardingPreferences
import com.sipun.sonora.navigation.SonoraApp
import com.sipun.sonora.ui.onboarding.WelcomeScreen
import com.sipun.sonora.ui.theme.SonoraTheme
import com.sipun.sonora.ui.update.UpdateContent

class MainActivity : ComponentActivity() {
    private var pendingAudioUri by mutableStateOf<Uri?>(null)
    private val updateCheckRequested = mutableStateOf(false)
    private val updateNotificationRequested = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AndroidMusicRepository.notifyMetadataChanged()
        enableEdgeToEdge()
        UpdateNotificationHelper.createChannel(this)
        handleUpdateIntent(intent)
        handleAudioIntent(intent)
        setContent { SonoraTheme { SonoraPermissionGate() } }
    }

    @Composable
    private fun SonoraPermissionGate() {
        val permissions = remember {
            buildList {
                add(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Manifest.permission.READ_MEDIA_AUDIO
                    } else {
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    }
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
        val musicPermission = permissions.first()
        val onboardingPreferences = remember(this) {
            OnboardingPreferences(applicationContext)
        }
        val initialPermissionGranted = remember {
            ContextCompat.checkSelfPermission(this, musicPermission) ==
                    PackageManager.PERMISSION_GRANTED
        }
        var permissionGranted by remember {
            mutableStateOf(initialPermissionGranted)
        }
        var welcomeComplete by remember {
            mutableStateOf(
                onboardingPreferences.isWelcomeComplete() || initialPermissionGranted
            )
        }
        var showExplanation by remember { mutableStateOf(false) }
        var hasRequestedOnce by remember { mutableStateOf(false) }

        LaunchedEffect(permissionGranted) {
            if (permissionGranted) requestBatteryOptimizationExemption(onboardingPreferences)
        }

        val launcher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { result ->
            val musicGranted = result[musicPermission] == true
            permissionGranted = musicGranted
            if (musicGranted) {
                onboardingPreferences.setWelcomeComplete()
                welcomeComplete = true
            } else {
                showExplanation = false
            }
        }

        fun requestMusicPermission() {
            val permanentlyDenied = hasRequestedOnce &&
                !shouldShowRequestPermissionRationale(musicPermission)
            if (permanentlyDenied) {
                val settingsIntent = Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.fromParts("package", packageName, null),
                )
                startActivity(settingsIntent)
            } else {
                hasRequestedOnce = true
                launcher.launch(permissions.toTypedArray())
            }
        }

        when {
            !welcomeComplete -> {
                WelcomeScreen(
                    onRequestMusicAccess = { requestMusicPermission() },
                )
            }

            permissionGranted -> {
                SonoraContent()
            }

            else -> {
                if (!showExplanation) {
                    PermissionRequiredScreen {
                        showExplanation = true
                    }
                } else {
                    AlertDialog(
                        onDismissRequest = { showExplanation = false },
                        title = { Text(stringResource(R.string.permission_title)) },
                        text = {
                            Text(stringResource(R.string.permission_explanation))
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showExplanation = false
                                    requestMusicPermission()
                                },
                            ) {
                                Text(stringResource(R.string.action_allow))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showExplanation = false }) {
                                Text(stringResource(R.string.action_not_now))
                            }
                        },
                    )
                }
            }
        }
    }

    @Composable
    private fun SonoraContent() {
        val appIcon = remember {
            requireNotNull(ContextCompat.getDrawable(this, R.drawable.sonora_icon_foreground))
                .toBitmap()
                .asImageBitmap()
        }
        val checkRequested by updateCheckRequested
        val notificationRequested by updateNotificationRequested

        SonoraApp(
            onCheckForUpdates = { updateCheckRequested.value = true },
            externalAudioUri = pendingAudioUri,
            onExternalAudioConsumed = { pendingAudioUri = null },
            overlayContent = {
                UpdateContent(
                    checkRequested = checkRequested,
                    onCheckRequestConsumed = { updateCheckRequested.value = false },
                    onRequestCheck = { updateCheckRequested.value = true },
                    notificationRequested = notificationRequested,
                    onNotificationRequestConsumed = {
                        updateNotificationRequested.value = false
                    },
                    appIcon = appIcon,
                )
            },
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleUpdateIntent(intent)
        handleAudioIntent(intent)
    }

    private fun handleAudioIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW || intent.data == null) return
        val mimeType = intent.resolveTypeIfNeeded(contentResolver)
        if (mimeType?.startsWith("audio/") != true && mimeType != "application/ogg") return
        pendingAudioUri = intent.data
    }

    @SuppressLint("BatteryLife")
    private fun requestBatteryOptimizationExemption(onboardingPreferences: OnboardingPreferences) {
        if (onboardingPreferences.hasPromptedBatteryOptimization()) return

        val powerManager = getSystemService(PowerManager::class.java) ?: return
        if (powerManager.isIgnoringBatteryOptimizations(packageName)) {
            onboardingPreferences.setBatteryOptimizationPrompted()
            return
        }

        onboardingPreferences.setBatteryOptimizationPrompted()
        try {
            startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    "package:$packageName".toUri(),
                ),
            )
        } catch (_: Exception) {
        }
    }

    private fun handleUpdateIntent(intent: Intent?) {
        when (intent?.action) {
            UpdateManager.ACTION_SHOW_UPDATE -> {
                updateNotificationRequested.value = true
            }

            UpdateManager.ACTION_INSTALL_UPDATE -> {
                updateNotificationRequested.value = true
                val installer = UpdateInstaller(applicationContext)
                if (
                    installer.installDownloadedUpdate() ==
                    UpdateInstaller.Result.PermissionRequired
                ) {
                    UpdateManager.setAwaitingInstallPermission(applicationContext, true)
                    installer.openInstallPermissionSettings()
                }
            }
        }
    }

    @Composable
    private fun PermissionRequiredScreen(onRequest: () -> Unit) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    stringResource(R.string.permission_required_title),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(R.string.permission_required_message),
                    modifier = Modifier.padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onRequest,
                    modifier = Modifier.padding(top = 20.dp)
                ) {
                    Text(stringResource(R.string.action_allow_access))
                }
            }
        }
    }
}

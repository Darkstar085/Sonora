package com.sipun.sonora.feature.settings

import android.Manifest
import android.app.WallpaperManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.sipun.sonora.R
import com.sipun.sonora.data.preferences.AppTheme
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.data.preferences.ThemePreferences
import com.sipun.sonora.ui.components.SonoraBackButton
import com.sipun.sonora.ui.theme.BrushScriptFont
import com.sipun.sonora.ui.theme.LocalAccentBrush
import com.sipun.sonora.ui.theme.accentGradientTint

private enum class SettingsCategory {
    APPEARANCE,
    PLAYBACK_AUDIO,
    EXCLUDED_FOLDERS,
    PERMISSIONS,
    ABOUT,
}

@Composable
fun SettingsScreen(
    onCheckForUpdates: () -> Unit = {},
) {
    val context = LocalContext.current
    val themePreferences = remember(context) {
        ThemePreferences.from(context.applicationContext)
    }
    val playbackPreferences = remember(context) {
        SonoraPreferences(context.applicationContext)
    }
    val selectedTheme by themePreferences.theme.collectAsStateWithLifecycle()
    val pureBlack by themePreferences.pureBlack.collectAsStateWithLifecycle()
    val dynamicColor by themePreferences.dynamicColor.collectAsStateWithLifecycle()
    val selectedPalette by themePreferences.dynamicPalette.collectAsStateWithLifecycle()
    val customColor by themePreferences.customColor.collectAsStateWithLifecycle()
    val accentStyle by themePreferences.accentStyle.collectAsStateWithLifecycle()
    val accentGradient by themePreferences.accentGradient.collectAsStateWithLifecycle()
    val customGradientStart by themePreferences.customGradientStart.collectAsStateWithLifecycle()
    val customGradientEnd by themePreferences.customGradientEnd.collectAsStateWithLifecycle()
    var resumePlayback by remember { mutableStateOf(playbackPreferences.resumePlayback()) }
    var gaplessPlayback by remember { mutableStateOf(playbackPreferences.gaplessPlayback()) }
    var crossfadeSeconds by remember { mutableIntStateOf(playbackPreferences.crossfadeSeconds()) }
    var normalizeVolume by remember { mutableStateOf(playbackPreferences.normalizeVolume()) }
    var keepScreenAwake by remember { mutableStateOf(playbackPreferences.keepScreenAwake()) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showSonoraDialog by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var showSupportSheet by remember { mutableStateOf(false) }
    var mediaManagementAllowed by remember(context) {
        mutableStateOf(
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    MediaStore.canManageMedia(context),
        )
    }
    var ringtoneAllowed by remember(context) {
        mutableStateOf(Settings.System.canWrite(context))
    }
    var installUpdatesAllowed by remember(context) {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    context.packageManager.canRequestPackageInstalls(),
        )
    }
    var batteryUnrestricted by remember(context) {
        mutableStateOf(
            (context.getSystemService(PowerManager::class.java))
                ?.isIgnoringBatteryOptimizations(context.packageName) == true,
        )
    }
    var musicPermissionAllowed by remember(context) {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Manifest.permission.READ_MEDIA_AUDIO
                } else {
                    Manifest.permission.READ_EXTERNAL_STORAGE
                },
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var photoPermissionAllowed by remember(context) {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_MEDIA_IMAGES,
                    ) == PackageManager.PERMISSION_GRANTED ||
                    (
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        "android.permission.READ_MEDIA_VISUAL_USER_SELECTED",
                                    ) == PackageManager.PERMISSION_GRANTED
                            ),
        )
    }
    var notificationPermissionAllowed by remember(context) {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED,
        )
    }

    fun refreshPermissionStates() {
        mediaManagementAllowed =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    MediaStore.canManageMedia(context)
        ringtoneAllowed = Settings.System.canWrite(context)
        installUpdatesAllowed =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    context.packageManager.canRequestPackageInstalls()
        batteryUnrestricted =
            (context.getSystemService(PowerManager::class.java))
                ?.isIgnoringBatteryOptimizations(context.packageName) == true
        musicPermissionAllowed = ContextCompat.checkSelfPermission(
            context,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            },
        ) == PackageManager.PERMISSION_GRANTED
        photoPermissionAllowed =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_MEDIA_IMAGES,
                    ) == PackageManager.PERMISSION_GRANTED ||
                    (
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        "android.permission.READ_MEDIA_VISUAL_USER_SELECTED",
                                    ) == PackageManager.PERMISSION_GRANTED
                            )
        notificationPermissionAllowed =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var wallpaperSeed by remember(context) { mutableStateOf(Color(0xFFE92B2B)) }

    DisposableEffect(context, dynamicColor) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1 || !dynamicColor) {
            onDispose { }
        } else {
            wallpaperSeed = readWallpaperSeed(context)
            val manager = WallpaperManager.getInstance(context)
            val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
                if ((which and WallpaperManager.FLAG_SYSTEM) != 0 && colors != null) {
                    wallpaperSeed = Color(colors.primaryColor.toArgb())
                }
            }
            val handler = Handler(Looper.getMainLooper())
            manager.addOnColorsChangedListener(listener, handler)
            onDispose { manager.removeOnColorsChangedListener(listener) }
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermissionStates()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val setupPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        refreshPermissionStates()
    }

    fun openMediaManagementSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_MANAGE_MEDIA).apply {
                        data = Uri.parse("package:" + context.packageName)
                    },
                )
            }
        }
    }

    fun openRingtoneSettings() {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + context.packageName),
                ),
            )
        }
    }

    fun openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + context.packageName),
                ),
            )
        }
    }

    fun openBatterySettings(enable: Boolean) {
        val action = if (enable) {
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
        } else {
            Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS
        }
        runCatching {
            context.startActivity(
                Intent(action).apply {
                    if (enable) {
                        data = Uri.parse("package:" + context.packageName)
                    }
                },
            )
        }
    }

    val darkTheme = pureBlack || when (selectedTheme) {
        AppTheme.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }

    val themeLabel = if (pureBlack) {
        stringResource(R.string.settings_pure_black)
    } else {
        when (selectedTheme) {
            AppTheme.LIGHT -> stringResource(R.string.settings_theme_light)
            AppTheme.DARK -> stringResource(R.string.settings_theme_dark)
            AppTheme.SYSTEM -> stringResource(R.string.settings_theme_device_default)
        }
    }

    var selectedCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    BackHandler(enabled = selectedCategory != null) { selectedCategory = null }

    val grantedPermissionsCount = listOf(
        mediaManagementAllowed,
        ringtoneAllowed,
        installUpdatesAllowed,
        batteryUnrestricted,
    ).count { it }
    val appVersionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
        }.getOrDefault("1.0")
    }

    AnimatedContent(
        targetState = selectedCategory,
        transitionSpec = {
            if (targetState != null) {
                (fadeIn() + slideInHorizontally { it / 6 }) togetherWith (fadeOut() + slideOutHorizontally { -it / 6 })
            } else {
                (fadeIn() + slideInHorizontally { -it / 6 }) togetherWith (fadeOut() + slideOutHorizontally { it / 6 })
            }
        },
        label = "settings_category",
    ) { category ->
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (category == null) {
                Column(Modifier.padding(top = 20.dp, bottom = 18.dp)) {
                    Text(
                        stringResource(R.string.settings_title),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = BrushScriptFont,
                            fontSize = 34.sp,
                            lineHeight = 40.sp,
                        ),
                    )
                    Text(
                        stringResource(R.string.settings_tagline),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = BrushScriptFont,
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                        ),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                SettingsGroupedCard {
                    SettingsHubRow(
                        icon = Icons.Default.Palette,
                        title = stringResource(R.string.settings_appearance),
                        subtitle = stringResource(R.string.settings_hub_appearance_detail),
                        onClick = { selectedCategory = SettingsCategory.APPEARANCE },
                    )
                    SettingsHubRow(
                        icon = Icons.Default.MusicNote,
                        title = stringResource(R.string.settings_hub_playback_title),
                        subtitle = stringResource(R.string.settings_hub_playback_detail),
                        onClick = { selectedCategory = SettingsCategory.PLAYBACK_AUDIO },
                    )
                    SettingsHubRow(
                        icon = Icons.Default.FolderOff,
                        title = stringResource(R.string.settings_excluded_folders),
                        subtitle = stringResource(R.string.settings_excluded_folders_detail),
                        onClick = { selectedCategory = SettingsCategory.EXCLUDED_FOLDERS },
                    )
                    SettingsHubRow(
                        icon = Icons.Default.VerifiedUser,
                        title = stringResource(R.string.settings_permissions),
                        subtitle = stringResource(R.string.settings_hub_permissions_detail),
                        onClick = { selectedCategory = SettingsCategory.PERMISSIONS },
                    )
                    SettingsHubRow(
                        icon = Icons.Default.Info,
                        title = stringResource(R.string.settings_about),
                        subtitle = stringResource(R.string.settings_hub_about_detail),
                        onClick = { selectedCategory = SettingsCategory.ABOUT },
                    )
                }
                Spacer(Modifier.height(112.dp))
            } else {
                val categoryTitle = when (category) {
                    SettingsCategory.APPEARANCE -> stringResource(R.string.settings_appearance)
                    SettingsCategory.PLAYBACK_AUDIO -> stringResource(R.string.settings_hub_playback_title)
                    SettingsCategory.EXCLUDED_FOLDERS -> stringResource(R.string.settings_excluded_folders)
                    SettingsCategory.PERMISSIONS -> stringResource(R.string.settings_permissions)
                    SettingsCategory.ABOUT -> stringResource(R.string.settings_about)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SonoraBackButton(onClick = { selectedCategory = null })
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = categoryTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                when (category) {
                    SettingsCategory.APPEARANCE -> {
                        AppearanceSettingsSection(
                            themePreferences = themePreferences,
                            selectedTheme = selectedTheme,
                            pureBlack = pureBlack,
                            dynamicColor = dynamicColor,
                            wallpaperSeed = wallpaperSeed,
                            darkTheme = darkTheme,
                            selectedPalette = selectedPalette,
                            customColor = customColor,
                            accentStyle = accentStyle,
                            accentGradient = accentGradient,
                            customGradientStart = customGradientStart,
                            customGradientEnd = customGradientEnd,
                        )
                    }

                    SettingsCategory.PLAYBACK_AUDIO -> {
                        PlaybackSettingsSection(
                            darkTheme = darkTheme,
                            resumePlayback = resumePlayback,
                            onResumePlaybackChange = {
                                resumePlayback = it
                                playbackPreferences.setResumePlayback(it)
                            },
                            gaplessPlayback = gaplessPlayback,
                            onGaplessPlaybackChange = {
                                gaplessPlayback = it
                                playbackPreferences.setGaplessPlayback(it)
                            },
                            crossfadeSeconds = crossfadeSeconds,
                            onCrossfadeChange = {
                                crossfadeSeconds = it
                                playbackPreferences.setCrossfadeSeconds(it)
                            },
                            normalizeVolume = normalizeVolume,
                            onNormalizeVolumeChange = {
                                normalizeVolume = it
                                playbackPreferences.setNormalizeVolume(it)
                            },
                            keepScreenAwake = keepScreenAwake,
                            onKeepScreenAwakeChange = {
                                keepScreenAwake = it
                                playbackPreferences.setKeepScreenAwake(it)
                            },
                        )
                    }

                    SettingsCategory.EXCLUDED_FOLDERS -> {
                        ExcludedFoldersSection(
                            onOpenFolderDialog = { showFolderDialog = true },
                        )
                    }

                    SettingsCategory.PERMISSIONS -> {
                        PermissionsSettingsSection(
                            musicPermissionAllowed = musicPermissionAllowed,
                            photoPermissionAllowed = photoPermissionAllowed,
                            notificationPermissionAllowed = notificationPermissionAllowed,
                            mediaManagementAllowed = mediaManagementAllowed,
                            ringtoneAllowed = ringtoneAllowed,
                            installUpdatesAllowed = installUpdatesAllowed,
                            batteryUnrestricted = batteryUnrestricted,
                            onRequestPermission = { setupPermissionLauncher.launch(it) },
                            onOpenMediaManagement = ::openMediaManagementSettings,
                            onOpenRingtoneSettings = ::openRingtoneSettings,
                            onOpenInstallUpdatesSettings = ::openInstallPermissionSettings,
                            onOpenBatterySettings = ::openBatterySettings,
                        )
                    }

                    SettingsCategory.ABOUT -> {
                        AboutSettingsSection(
                            appVersionName = appVersionName,
                            onCheckForUpdates = onCheckForUpdates,
                        )
                    }
                }
                Spacer(Modifier.height(112.dp))
            }
        }
    }

    if (showFolderDialog) {
        FolderManagementDialog(
            onDismiss = { showFolderDialog = false }
        )
}
}

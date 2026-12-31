package com.sipun.sonora.feature.settings

import android.Manifest
import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.net.toUri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sipun.sonora.R
import com.sipun.sonora.data.preferences.AppTheme
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.data.preferences.ThemePreferences
import com.sipun.sonora.ui.components.SonoraBackButton
import com.sipun.sonora.ui.theme.BrushScriptFont
import com.sipun.sonora.ui.theme.LocalGlassBackdrop
import com.sipun.sonora.ui.theme.LocalInsideGlassBackdrop
import com.sipun.sonora.ui.theme.SonoraBackdropBox
import com.sipun.sonora.ui.theme.classifyWindowLayout
import com.sipun.sonora.ui.theme.readWallpaperSeed
import io.github.itshedimisawi.vitro.rememberGlassBackdrop

private enum class SettingsCategory {
    APPEARANCE,
    PLAYBACK_AUDIO,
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
    val liquidGlass by themePreferences.liquidGlass.collectAsStateWithLifecycle()
    val glassTint by themePreferences.glassTint.collectAsStateWithLifecycle()
    val animatedAlbumArt by themePreferences.animatedAlbumArt.collectAsStateWithLifecycle()
    val fullScreenAlbumArt by themePreferences.fullScreenAlbumArt.collectAsStateWithLifecycle()
    val paintEveryCover by themePreferences.paintEveryCover.collectAsStateWithLifecycle()
    var resumePlayback by rememberSaveable { mutableStateOf(playbackPreferences.resumePlayback()) }
    val gaplessPlayback by playbackPreferences.gaplessPlaybackFlow.collectAsStateWithLifecycle()
    val crossfadeSeconds by playbackPreferences.crossfadeSecondsFlow.collectAsStateWithLifecycle()
    val normalizeVolume by playbackPreferences.normalizeVolumeFlow.collectAsStateWithLifecycle()
    val replayGainMode by playbackPreferences.replayGainModeFlow.collectAsStateWithLifecycle()
    val replayGainPreampDb by playbackPreferences.replayGainPreampDbFlow.collectAsStateWithLifecycle()
    val autoEmbedLyrics by playbackPreferences.autoEmbedLyricsFlow.collectAsStateWithLifecycle()
    val keepScreenAwake by playbackPreferences.keepScreenAwakeFlow.collectAsStateWithLifecycle()
    var showFolderDialog by rememberSaveable { mutableStateOf(false) }
    var showSupportSheet by rememberSaveable { mutableStateOf(false) }
    var showLicenseSheet by rememberSaveable { mutableStateOf(false) }
    var mediaManagementAllowed by remember(context) {
        mutableStateOf(
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    runCatching { MediaStore.canManageMedia(context) }.getOrDefault(false),
        )
    }
    var ringtoneAllowed by remember(context) {
        mutableStateOf(runCatching { Settings.System.canWrite(context) }.getOrDefault(false))
    }
    var installUpdatesAllowed by remember(context) {
        mutableStateOf(
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        )
    }
    var batteryUnrestricted by remember(context) {
        mutableStateOf(
            runCatching {
                context.getSystemService(PowerManager::class.java)
                    ?.isIgnoringBatteryOptimizations(context.packageName) == true
            }.getOrDefault(false),
        )
    }
    var musicPermissionAllowed by remember(context) {
        mutableStateOf(
            runCatching {
                ContextCompat.checkSelfPermission(
                    context,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Manifest.permission.READ_MEDIA_AUDIO
                    } else {
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    },
                ) == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false),
        )
    }
    var notificationPermissionAllowed by remember(context) {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    runCatching {
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                    }.getOrDefault(false),
        )
    }

    fun refreshPermissionStates() {
        mediaManagementAllowed =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    runCatching { MediaStore.canManageMedia(context) }.getOrDefault(false)
        ringtoneAllowed = runCatching { Settings.System.canWrite(context) }.getOrDefault(false)
        installUpdatesAllowed =
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        batteryUnrestricted = runCatching {
            context.getSystemService(PowerManager::class.java)
                ?.isIgnoringBatteryOptimizations(context.packageName) == true
        }.getOrDefault(false)
        musicPermissionAllowed = runCatching {
            ContextCompat.checkSelfPermission(
                context,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Manifest.permission.READ_MEDIA_AUDIO
                } else {
                    Manifest.permission.READ_EXTERNAL_STORAGE
                },
            ) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        notificationPermissionAllowed =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    runCatching {
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                    }.getOrDefault(false)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var wallpaperSeed by remember(context) { mutableStateOf(Color(0xFFE92B2B)) }

    DisposableEffect(context, dynamicColor) {
        if (!dynamicColor) {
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
            try {
                manager.addOnColorsChangedListener(listener, handler)
            } catch (_: Exception) {
            }
            onDispose {
                try {
                    manager.removeOnColorsChangedListener(listener)
                } catch (_: Exception) {
                }
            }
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
            try {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_MANAGE_MEDIA).apply {
                        data = "package:${context.packageName}".toUri()
                    },
                )
            } catch (_: Exception) {
            }
        }
    }

    fun openRingtoneSettings() {
        try {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    "package:${context.packageName}".toUri(),
                ),
            )
        } catch (_: Exception) {
        }
    }

    fun openInstallPermissionSettings() {
        try {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    "package:${context.packageName}".toUri(),
                ),
            )
        } catch (_: Exception) {
        }
    }

    @SuppressLint("BatteryLife")
    fun openBatterySettings(enable: Boolean) {
        val action = if (enable) {
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
        } else {
            Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS
        }
        try {
            context.startActivity(
                Intent(action).apply {
                    if (enable) {
                        data = "package:${context.packageName}".toUri()
                    }
                },
            )
        } catch (_: Exception) {
        }
    }

    val darkTheme = when (selectedTheme) {
        AppTheme.SYSTEM -> isSystemInDarkTheme()
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }

    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCategory = selectedCategoryName?.let { name ->
        SettingsCategory.entries.firstOrNull { it.name == name }
    }

    val appVersionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
        }.getOrDefault("1.0")
    }

    val settingsBackdrop = rememberGlassBackdrop()
    androidx.compose.runtime.CompositionLocalProvider(
        LocalGlassBackdrop provides settingsBackdrop,
        LocalInsideGlassBackdrop provides false,
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
    SonoraBackdropBox(backdrop = settingsBackdrop, modifier = Modifier.fillMaxSize()) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        val layout = classifyWindowLayout(maxWidth, maxHeight)
        val useTwoPane = layout.useExpandedTwoPane

        BackHandler(enabled = !useTwoPane && selectedCategory != null) {
            selectedCategoryName = null
        }

        if (useTwoPane) {
            val activeCategory = selectedCategory ?: SettingsCategory.APPEARANCE
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Column(
                    modifier = Modifier
                        .width(340.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                ) {
                    SettingsHubHeader()
                    SettingsHubList(
                        selectedCategory = activeCategory,
                        onSelectCategory = { selectedCategoryName = it.name },
                        onOpenFolderDialog = { showFolderDialog = true },
                    )
                    Spacer(Modifier.height(112.dp))
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Text(
                            text = categoryTitle(activeCategory),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 18.dp, bottom = 16.dp),
                        )
                        SettingsCategoryDetail(
                            category = activeCategory,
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
                            liquidGlass = liquidGlass,
                            glassTint = glassTint,
                            animatedAlbumArt = animatedAlbumArt,
                            fullScreenAlbumArt = fullScreenAlbumArt,
                            paintEveryCover = paintEveryCover,
                            resumePlayback = resumePlayback,
                            onResumePlaybackChange = {
                                resumePlayback = it
                                playbackPreferences.setResumePlayback(it)
                            },
                            gaplessPlayback = gaplessPlayback,
                            onGaplessPlaybackChange = playbackPreferences::setGaplessPlayback,
                            crossfadeSeconds = crossfadeSeconds,
                            onCrossfadeChange = playbackPreferences::setCrossfadeSeconds,
                            normalizeVolume = normalizeVolume,
                            onNormalizeVolumeChange = playbackPreferences::setNormalizeVolume,
                            replayGainMode = replayGainMode,
                            onReplayGainModeChange = playbackPreferences::setReplayGainMode,
                            replayGainPreampDb = replayGainPreampDb,
                            onReplayGainPreampChange = playbackPreferences::setReplayGainPreampDb,
                            autoEmbedLyrics = autoEmbedLyrics,
                            onAutoEmbedLyricsChange = playbackPreferences::setAutoEmbedLyrics,
                            keepScreenAwake = keepScreenAwake,
                            onKeepScreenAwakeChange = playbackPreferences::setKeepScreenAwake,
                            musicPermissionAllowed = musicPermissionAllowed,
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
                            appVersionName = appVersionName,
                            onCheckForUpdates = onCheckForUpdates,
                            onShowSupport = { showSupportSheet = true },
                            onShowLicense = { showLicenseSheet = true },
                        )
                        Spacer(Modifier.height(112.dp))
                    }
                }
            }
        } else {
            AnimatedContent(
                targetState = selectedCategory,
                transitionSpec = {
                    if (targetState != null) {
                        (fadeIn() + slideInHorizontally { it / 6 }) togetherWith
                                (fadeOut() + slideOutHorizontally { -it / 6 })
                    } else {
                        (fadeIn() + slideInHorizontally { -it / 6 }) togetherWith
                                (fadeOut() + slideOutHorizontally { it / 6 })
                    }
                },
                label = "settings_category",
            ) { category ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        if (category == null) {
                            SettingsHubHeader()
                            SettingsHubList(
                                selectedCategory = null,
                                onSelectCategory = { selectedCategoryName = it.name },
                                onOpenFolderDialog = { showFolderDialog = true },
                            )
                            Spacer(Modifier.height(112.dp))
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp, bottom = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SonoraBackButton(onClick = { selectedCategoryName = null })
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = categoryTitle(category),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            SettingsCategoryDetail(
                                category = category,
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
                                liquidGlass = liquidGlass,
                                glassTint = glassTint,
                                animatedAlbumArt = animatedAlbumArt,
                                fullScreenAlbumArt = fullScreenAlbumArt,
                                paintEveryCover = paintEveryCover,
                                resumePlayback = resumePlayback,
                                onResumePlaybackChange = {
                                    resumePlayback = it
                                    playbackPreferences.setResumePlayback(it)
                                },
                                gaplessPlayback = gaplessPlayback,
                                onGaplessPlaybackChange = playbackPreferences::setGaplessPlayback,
                                crossfadeSeconds = crossfadeSeconds,
                                onCrossfadeChange = playbackPreferences::setCrossfadeSeconds,
                                normalizeVolume = normalizeVolume,
                                onNormalizeVolumeChange = playbackPreferences::setNormalizeVolume,
                                replayGainMode = replayGainMode,
                                onReplayGainModeChange = playbackPreferences::setReplayGainMode,
                                replayGainPreampDb = replayGainPreampDb,
                                onReplayGainPreampChange = playbackPreferences::setReplayGainPreampDb,
                                autoEmbedLyrics = autoEmbedLyrics,
                                onAutoEmbedLyricsChange = playbackPreferences::setAutoEmbedLyrics,
                                keepScreenAwake = keepScreenAwake,
                                onKeepScreenAwakeChange = playbackPreferences::setKeepScreenAwake,
                                musicPermissionAllowed = musicPermissionAllowed,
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
                                appVersionName = appVersionName,
                                onCheckForUpdates = onCheckForUpdates,
                                onShowSupport = { showSupportSheet = true },
                                onShowLicense = { showLicenseSheet = true },
                            )
                            Spacer(Modifier.height(112.dp))
                        }
                    }
                }
            }
        }
    }
    }

    if (showFolderDialog) {
        FolderManagementDialog(
            onDismiss = { showFolderDialog = false },
        )
    }
    if (showSupportSheet) {
        AboutSupportSheet(onDismiss = { showSupportSheet = false })
    }
    if (showLicenseSheet) {
        AboutLicenseSheet(onDismiss = { showLicenseSheet = false })
    }
    }
    }
}

@Composable
private fun SettingsHubHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 18.dp),
    ) {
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
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun SettingsHubList(
    selectedCategory: SettingsCategory?,
    onSelectCategory: (SettingsCategory) -> Unit,
    onOpenFolderDialog: () -> Unit,
) {
    SettingsGroupedCard {
        val dividerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        SettingsHubRow(
            icon = Icons.Default.Palette,
            title = stringResource(R.string.settings_appearance),
            subtitle = stringResource(R.string.settings_hub_appearance_detail),
            selected = selectedCategory == SettingsCategory.APPEARANCE,
            onClick = { onSelectCategory(SettingsCategory.APPEARANCE) },
        )
        HorizontalDivider(
            modifier = Modifier.padding(start = 74.dp, end = 16.dp),
            thickness = 0.75.dp,
            color = dividerColor,
        )
        SettingsHubRow(
            icon = Icons.Default.MusicNote,
            title = stringResource(R.string.settings_hub_playback_title),
            subtitle = stringResource(R.string.settings_hub_playback_detail),
            selected = selectedCategory == SettingsCategory.PLAYBACK_AUDIO,
            onClick = { onSelectCategory(SettingsCategory.PLAYBACK_AUDIO) },
        )
        HorizontalDivider(
            modifier = Modifier.padding(start = 74.dp, end = 16.dp),
            thickness = 0.75.dp,
            color = dividerColor,
        )
        SettingsHubRow(
            icon = Icons.Default.FolderOff,
            title = stringResource(R.string.settings_excluded_folders),
            subtitle = stringResource(R.string.settings_excluded_folders_detail),
            selected = false,
            onClick = onOpenFolderDialog,
        )
        HorizontalDivider(
            modifier = Modifier.padding(start = 74.dp, end = 16.dp),
            thickness = 0.75.dp,
            color = dividerColor,
        )
        SettingsHubRow(
            icon = Icons.Default.VerifiedUser,
            title = stringResource(R.string.settings_permissions),
            subtitle = stringResource(R.string.settings_hub_permissions_detail),
            selected = selectedCategory == SettingsCategory.PERMISSIONS,
            onClick = { onSelectCategory(SettingsCategory.PERMISSIONS) },
        )
        HorizontalDivider(
            modifier = Modifier.padding(start = 74.dp, end = 16.dp),
            thickness = 0.75.dp,
            color = dividerColor,
        )
        SettingsHubRow(
            icon = Icons.Default.Info,
            title = stringResource(R.string.settings_about),
            subtitle = stringResource(R.string.settings_hub_about_detail),
            selected = selectedCategory == SettingsCategory.ABOUT,
            onClick = { onSelectCategory(SettingsCategory.ABOUT) },
        )
    }
}

@Composable
private fun categoryTitle(category: SettingsCategory): String = when (category) {
    SettingsCategory.APPEARANCE -> stringResource(R.string.settings_appearance)
    SettingsCategory.PLAYBACK_AUDIO -> stringResource(R.string.settings_hub_playback_title)
    SettingsCategory.PERMISSIONS -> stringResource(R.string.settings_permissions)
    SettingsCategory.ABOUT -> stringResource(R.string.settings_about)
}

@Composable
private fun SettingsCategoryDetail(
    category: SettingsCategory,
    themePreferences: ThemePreferences,
    selectedTheme: AppTheme,
    pureBlack: Boolean,
    dynamicColor: Boolean,
    wallpaperSeed: Color,
    darkTheme: Boolean,
    selectedPalette: com.sipun.sonora.data.preferences.DynamicPalette,
    customColor: Int,
    accentStyle: com.sipun.sonora.data.preferences.AccentStyle,
    accentGradient: com.sipun.sonora.data.preferences.AccentGradient,
    customGradientStart: Int,
    customGradientEnd: Int,
    liquidGlass: Boolean,
    glassTint: Float,
    animatedAlbumArt: Boolean,
    fullScreenAlbumArt: Boolean,
    paintEveryCover: Boolean,
    resumePlayback: Boolean,
    onResumePlaybackChange: (Boolean) -> Unit,
    gaplessPlayback: Boolean,
    onGaplessPlaybackChange: (Boolean) -> Unit,
    crossfadeSeconds: Int,
    onCrossfadeChange: (Int) -> Unit,
    normalizeVolume: Boolean,
    onNormalizeVolumeChange: (Boolean) -> Unit,
    replayGainMode: com.sipun.sonora.data.media.ReplayGainMode,
    onReplayGainModeChange: (com.sipun.sonora.data.media.ReplayGainMode) -> Unit,
    replayGainPreampDb: Float,
    onReplayGainPreampChange: (Float) -> Unit,
    autoEmbedLyrics: Boolean,
    onAutoEmbedLyricsChange: (Boolean) -> Unit,
    keepScreenAwake: Boolean,
    onKeepScreenAwakeChange: (Boolean) -> Unit,
    musicPermissionAllowed: Boolean,
    notificationPermissionAllowed: Boolean,
    mediaManagementAllowed: Boolean,
    ringtoneAllowed: Boolean,
    installUpdatesAllowed: Boolean,
    batteryUnrestricted: Boolean,
    onRequestPermission: (String) -> Unit,
    onOpenMediaManagement: () -> Unit,
    onOpenRingtoneSettings: () -> Unit,
    onOpenInstallUpdatesSettings: () -> Unit,
    onOpenBatterySettings: (Boolean) -> Unit,
    appVersionName: String,
    onCheckForUpdates: () -> Unit,
    onShowSupport: () -> Unit,
    onShowLicense: () -> Unit,
) {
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
                liquidGlass = liquidGlass,
                glassTint = glassTint,
                animatedAlbumArt = animatedAlbumArt,
                fullScreenAlbumArt = fullScreenAlbumArt,
                paintEveryCover = paintEveryCover,
            )
        }

        SettingsCategory.PLAYBACK_AUDIO -> {
            PlaybackSettingsSection(
                darkTheme = darkTheme,
                resumePlayback = resumePlayback,
                onResumePlaybackChange = onResumePlaybackChange,
                gaplessPlayback = gaplessPlayback,
                onGaplessPlaybackChange = onGaplessPlaybackChange,
                crossfadeSeconds = crossfadeSeconds,
                onCrossfadeChange = onCrossfadeChange,
                normalizeVolume = normalizeVolume,
                onNormalizeVolumeChange = onNormalizeVolumeChange,
                replayGainMode = replayGainMode,
                onReplayGainModeChange = onReplayGainModeChange,
                replayGainPreampDb = replayGainPreampDb,
                onReplayGainPreampChange = onReplayGainPreampChange,
                autoEmbedLyrics = autoEmbedLyrics,
                onAutoEmbedLyricsChange = onAutoEmbedLyricsChange,
                keepScreenAwake = keepScreenAwake,
                onKeepScreenAwakeChange = onKeepScreenAwakeChange,
            )
        }

        SettingsCategory.PERMISSIONS -> {
            PermissionsSettingsSection(
                musicPermissionAllowed = musicPermissionAllowed,
                notificationPermissionAllowed = notificationPermissionAllowed,
                mediaManagementAllowed = mediaManagementAllowed,
                ringtoneAllowed = ringtoneAllowed,
                installUpdatesAllowed = installUpdatesAllowed,
                batteryUnrestricted = batteryUnrestricted,
                onRequestPermission = onRequestPermission,
                onOpenMediaManagement = onOpenMediaManagement,
                onOpenRingtoneSettings = onOpenRingtoneSettings,
                onOpenInstallUpdatesSettings = onOpenInstallUpdatesSettings,
                onOpenBatterySettings = onOpenBatterySettings,
            )
        }

        SettingsCategory.ABOUT -> {
            AboutSettingsSection(
                appVersionName = appVersionName,
                onCheckForUpdates = onCheckForUpdates,
                onShowSupport = onShowSupport,
                onShowLicense = onShowLicense,
            )
        }
    }
}

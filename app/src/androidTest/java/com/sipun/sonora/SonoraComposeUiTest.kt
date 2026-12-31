package com.sipun.sonora

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.moveTo
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sipun.sonora.core.update.AppUpdate
import com.sipun.sonora.data.preferences.AccentGradient
import com.sipun.sonora.data.preferences.AccentStyle
import com.sipun.sonora.data.preferences.AppTheme
import com.sipun.sonora.data.preferences.DynamicPalette
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.data.preferences.ThemePreferences
import com.sipun.sonora.feature.settings.AboutLicenseSheet
import com.sipun.sonora.feature.settings.AboutSettingsSection
import com.sipun.sonora.feature.settings.AboutSupportSheet
import com.sipun.sonora.feature.settings.AppearanceSettingsSection
import com.sipun.sonora.feature.settings.CustomColorSelector
import com.sipun.sonora.ui.components.AddToPlaylistDialog
import com.sipun.sonora.ui.components.SonoraBackButton
import com.sipun.sonora.ui.components.SonoraSearchBar
import com.sipun.sonora.ui.components.UpdateDialog
import com.sipun.sonora.ui.onboarding.WelcomeScreen
import com.sipun.sonora.ui.theme.ConcentricPillButton
import com.sipun.sonora.ui.theme.SonoraTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SonoraComposeUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context by lazy { InstrumentationRegistry.getInstrumentation().targetContext }
    private var savedPrefsSnapshot: Map<String, Any?> = emptyMap()

    @Before
    fun setUp() {
        savedPrefsSnapshot = context.getSharedPreferences("sonora_preferences", Context.MODE_PRIVATE).all.toMap()
    }

    @After
    fun tearDown() {
        @Suppress("UNCHECKED_CAST")
        context.getSharedPreferences("sonora_preferences", Context.MODE_PRIVATE).edit().apply {
            clear()
            savedPrefsSnapshot.forEach { (key, value) ->
                when (value) {
                    is Boolean -> putBoolean(key, value)
                    is Int -> putInt(key, value)
                    is Long -> putLong(key, value)
                    is Float -> putFloat(key, value)
                    is String -> putString(key, value)
                    is Set<*> -> putStringSet(key, value as Set<String>)
                }
            }
            commit()
        }
    }

    @Test
    fun welcomeScreen_navigatesThroughAllThreePages() {
        var requested = false
        composeRule.setContent {
            SonoraTheme {
                WelcomeScreen(onRequestMusicAccess = { requested = true })
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.welcome_action_get_started)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.action_continue)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.welcome_action_allow_music_access)).performClick()
        assertTrue(requested)
    }

    @Test
    fun sonoraSearchBar_updatesQueryOnInput() {
        var query = ""
        composeRule.setContent {
            SonoraTheme {
                SonoraSearchBar(value = query, onValueChange = { query = it })
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.search_music)).performTextInput("Ocean")
        assertEquals("Ocean", query)
    }

    @Test
    fun sonoraBackButton_invokesCallback() {
        var clicked = false
        composeRule.setContent {
            SonoraTheme {
                SonoraBackButton(onClick = { clicked = true })
            }
        }

        composeRule.onNodeWithContentDescription(context.getString(R.string.action_back)).performClick()
        assertTrue(clicked)
    }

    @Test
    fun updateDialog_displaysSizeLabelAndActions() {
        var downloaded = false
        var dismissed = false
        val update = AppUpdate(
            tag = "v9.9",
            version = "9.9",
            name = "Sonora 9.9",
            notes = "Faster lyrics\nFixed widget",
            downloadUrl = "https://example.com/Sonora_v9.9.apk",
            fileName = "Sonora_v9.9.apk",
            size = 2 * 1024 * 1024L,
            digest = "sha256:" + "0".repeat(64),
            releaseDate = "Dec 30, 2026",
        )
        composeRule.setContent {
            SonoraTheme {
                UpdateDialog(
                    update = update,
                    appIcon = ImageBitmap(16, 16),
                    onDownload = { downloaded = true },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.update_info_size)).assertIsDisplayed()
        composeRule.onNodeWithText("9.9").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.update_action_download)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.action_later)).performClick()
        assertTrue(downloaded)
        assertTrue(dismissed)
    }

    @Test
    fun updateDialog_whenDownloading_omitsTrailingEllipsis() {
        val update = AppUpdate(
            tag = "v9.9",
            version = "9.9",
            name = "Sonora 9.9",
            notes = "Clean label",
            downloadUrl = "https://example.com/Sonora_v9.9.apk",
            fileName = "Sonora_v9.9.apk",
            size = 2 * 1024 * 1024L,
            digest = "sha256:" + "0".repeat(64),
            releaseDate = "Dec 31, 2026",
        )
        composeRule.setContent {
            SonoraTheme {
                UpdateDialog(
                    update = update,
                    appIcon = ImageBitmap(16, 16),
                    isDownloading = true,
                    onDownload = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.onNodeWithText("Downloading").assertIsDisplayed()
    }

    @Test
    fun appearanceSettings_rendersDynamicPaletteSelectorAndThemeControls() {
        val themePrefs = ThemePreferences.from(context)
        composeRule.setContent {
            SonoraTheme {
                AppearanceSettingsSection(
                    themePreferences = themePrefs,
                    selectedTheme = AppTheme.LIGHT,
                    pureBlack = false,
                    dynamicColor = true,
                    wallpaperSeed = Color(0xFFE92B2B),
                    darkTheme = false,
                    selectedPalette = DynamicPalette.MONOCHROME,
                    customColor = 0xFFE92B2B.toInt(),
                    accentStyle = AccentStyle.SOLID,
                    accentGradient = AccentGradient.SUNSET,
                    customGradientStart = 0xFFE92DE2.toInt(),
                    customGradientEnd = 0xFF4A00E0.toInt(),
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.settings_palette_style)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_theme_dark_short)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_theme_light_short)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_theme_system_short)).assertIsDisplayed()
    }

    @Test
    fun addToPlaylistDialog_createsNewPlaylistAndShowsIt() {
        val prefs = SonoraPreferences(context)
        val playlistName = "Compose Test ${System.currentTimeMillis()}"
        composeRule.setContent {
            SonoraTheme {
                AddToPlaylistDialog(songId = 42L, preferences = prefs, onDismiss = {})
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.action_create_new_playlist)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.playlist_name)).performTextInput(playlistName)
        composeRule.onNodeWithText(context.getString(R.string.action_create)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(playlistName).assertIsDisplayed()
        prefs.playlists().firstOrNull { it.name == playlistName }?.let { prefs.deletePlaylist(it.id) }
    }

    @Test
    fun aboutSettingsSection_displaysHeroLicenseRowAndTriggersCallbacks() {
        var checkUpdatesClicked = false
        var supportClicked = false
        var licenseClicked = false
        composeRule.setContent {
            SonoraTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    AboutSettingsSection(
                        appVersionName = "1.2.3",
                        onCheckForUpdates = { checkUpdatesClicked = true },
                        onShowSupport = { supportClicked = true },
                        onShowLicense = { licenseClicked = true },
                    )
                }
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.about_version_format, "1.2.3")).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.about_check_updates)).performScrollTo().performClick()
        composeRule.onNodeWithText(context.getString(R.string.about_support_title)).performScrollTo().performClick()
        composeRule.onNodeWithText(context.getString(R.string.about_license_detail)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.about_copyright)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.about_license_title)).performScrollTo().performClick()
        assertTrue(checkUpdatesClicked)
        assertTrue(supportClicked)
        assertTrue(licenseClicked)
    }

    @Test
    fun aboutLicenseSheet_displaysMitTextAndCloses() {
        var dismissed = false
        composeRule.setContent {
            SonoraTheme {
                AboutLicenseSheet(onDismiss = { dismissed = true })
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.about_license_sheet_title)).assertIsDisplayed()
        composeRule.onNodeWithText("Permission is hereby granted", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_close)).performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) { dismissed }
        assertTrue(dismissed)
    }

    @Test
    fun aboutSupportSheet_displaysOptionsAndCloses() {
        val dismissed = androidx.compose.runtime.mutableStateOf(false)
        val modalSheetCount = androidx.compose.runtime.mutableIntStateOf(0)
        composeRule.setContent {
            SonoraTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.sipun.sonora.ui.theme.LocalModalSheetCount provides modalSheetCount,
                ) {
                    if (!dismissed.value) {
                        AboutSupportSheet(onDismiss = { dismissed.value = true })
                    }
                }
            }
        }

        composeRule.waitForIdle()
        assertEquals(1, modalSheetCount.intValue)
        composeRule.onNodeWithText(context.getString(R.string.about_support_sheet_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.about_support_upi)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.about_support_paypal)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.about_support_kofi)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_close)).performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) { dismissed.value }
        composeRule.waitForIdle()
        assertTrue(dismissed.value)
        assertEquals(0, modalSheetCount.intValue)
    }

    @Test
    fun concentricPillButton_respectsEnabledState() {
        var enabledClicks = 0
        var disabledClicks = 0
        composeRule.setContent {
            SonoraTheme {
                androidx.compose.foundation.layout.Column {
                    ConcentricPillButton(onClick = { enabledClicks++ }, enabled = true) {
                        Text("Active Pill")
                    }
                    ConcentricPillButton(onClick = { disabledClicks++ }, enabled = false) {
                        Text("Disabled Pill")
                    }
                }
            }
        }

        composeRule.onNodeWithText("Active Pill").performClick()
        composeRule.onNodeWithText("Disabled Pill").performClick()
        assertEquals(1, enabledClicks)
        assertEquals(0, disabledClicks)
    }

    @Test
    fun customColorSelector_displaysLiveHexBadge() {
        composeRule.setContent {
            SonoraTheme {
                CustomColorSelector(
                    color = Color(0xFFE92B2B),
                    style = AccentStyle.SOLID,
                    gradient = AccentGradient.SUNSET,
                    onColorChange = {},
                    onStyleChange = {},
                    onGradientChange = {},
                    customGradientStart = 0xFFE92DE2.toInt(),
                    customGradientEnd = 0xFF4A00E0.toInt(),
                    onCustomGradientChange = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("#E92B2B").assertIsDisplayed()
    }

    @Test
    fun appearanceSettings_showsLiquidGlassAndNowPlayingToggles() {
        val themePrefs = ThemePreferences.from(context)
        composeRule.setContent {
            SonoraTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    AppearanceSettingsSection(
                        themePreferences = themePrefs,
                        selectedTheme = AppTheme.DARK,
                        pureBlack = true,
                        dynamicColor = false,
                        wallpaperSeed = Color(0xFFE92B2B),
                        darkTheme = true,
                        selectedPalette = DynamicPalette.TONAL_SPOT,
                        customColor = 0xFFE92B2B.toInt(),
                        accentStyle = AccentStyle.SOLID,
                        accentGradient = AccentGradient.SUNSET,
                        customGradientStart = 0xFFE92DE2.toInt(),
                        customGradientEnd = 0xFF4A00E0.toInt(),
                        liquidGlass = true,
                        glassTint = 0.5f,
                        animatedAlbumArt = true,
                        fullScreenAlbumArt = true,
                        paintEveryCover = true,
                    )
                }
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.settings_glass_clear)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_glass_tinted)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_animated_album_art)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_fullscreen_album_art)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_paint_every_cover)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun appearanceSettings_hidesNowPlayingOptionsWhenLiquidGlassIsOff() {
        val themePrefs = ThemePreferences.from(context)
        composeRule.setContent {
            SonoraTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    AppearanceSettingsSection(
                        themePreferences = themePrefs,
                        selectedTheme = AppTheme.DARK,
                        pureBlack = true,
                        dynamicColor = false,
                        wallpaperSeed = Color(0xFFE92B2B),
                        darkTheme = true,
                        selectedPalette = DynamicPalette.TONAL_SPOT,
                        customColor = 0xFFE92B2B.toInt(),
                        accentStyle = AccentStyle.SOLID,
                        accentGradient = AccentGradient.SUNSET,
                        customGradientStart = 0xFFE92DE2.toInt(),
                        customGradientEnd = 0xFF4A00E0.toInt(),
                        liquidGlass = false,
                        glassTint = 0.5f,
                        animatedAlbumArt = true,
                        fullScreenAlbumArt = true,
                        paintEveryCover = true,
                    )
                }
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.settings_glass_clear)).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.settings_glass_tinted)).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.settings_section_now_playing)).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.settings_animated_album_art)).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.settings_fullscreen_album_art)).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.settings_paint_every_cover)).assertDoesNotExist()
    }

    @Test
    fun playbackSettings_crossfadeToggleShowsAndHidesSlider() {
        val secondsState = androidx.compose.runtime.mutableIntStateOf(0)
        composeRule.setContent {
            SonoraTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    com.sipun.sonora.feature.settings.PlaybackSettingsSection(
                        darkTheme = true,
                        resumePlayback = false,
                        onResumePlaybackChange = {},
                        gaplessPlayback = true,
                        onGaplessPlaybackChange = {},
                        crossfadeSeconds = secondsState.intValue,
                        onCrossfadeChange = { secondsState.intValue = it },
                        normalizeVolume = false,
                        onNormalizeVolumeChange = {},
                        keepScreenAwake = false,
                        onKeepScreenAwakeChange = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.settings_crossfade_off)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("1 s").assertDoesNotExist()
        secondsState.intValue = 6
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 s").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("12 s").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun sonoraFloatingGlassMenu_displaysQuickActionsSubtitlesAndDismisses() {
        var dismissed = false
        var quickClicked = false
        var itemClicked = false
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.ui.theme.SonoraFloatingGlassMenu(
                    quickActions = listOf(
                        com.sipun.sonora.ui.theme.SonoraMenuQuickAction(
                            icon = androidx.compose.material.icons.Icons.Default.Star,
                            label = "Favorite",
                            onClick = { quickClicked = true },
                        ),
                    ),
                    items = listOf(
                        com.sipun.sonora.ui.theme.SonoraMenuItem(
                            icon = androidx.compose.material.icons.Icons.Default.Album,
                            label = "Go to Album",
                            subtitle = "Night Drive",
                            onClick = { itemClicked = true },
                        ),
                    ),
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithText("Favorite").assertIsDisplayed()
        composeRule.onNodeWithText("Go to Album").assertIsDisplayed()
        composeRule.onNodeWithText("Night Drive").assertIsDisplayed()
        composeRule.onNodeWithText("Go to Album").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) { dismissed }
        assertTrue(dismissed)
        assertTrue(itemClicked)
        assertEquals(false, quickClicked)
    }

    @Test
    fun songMoreButton_opensFloatingGlassMenuWithQuickActions() {
        val prefs = SonoraPreferences(context)
        val song = com.sipun.sonora.domain.Song(
            id = 9001L,
            title = "Glass Menu Track",
            artist = "Aria Sen",
            album = "Night Drive",
            durationMs = 180_000L,
            uri = "content://media/external/audio/media/9001",
        )
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.ui.components.SongMoreButton(
                    song = song,
                    preferences = prefs,
                    onOpenAlbum = {},
                    onOpenArtist = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription(context.getString(R.string.more_options)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.action_quick_favorite)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_quick_playlist)).assertIsDisplayed()
        composeRule.onNodeWithText("Night Drive").assertIsDisplayed()
        composeRule.onNodeWithText("Aria Sen").assertIsDisplayed()
    }

    @Test
    fun sonoraSwitch_togglesOnTap() {
        val checked = androidx.compose.runtime.mutableStateOf(false)
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.ui.theme.SonoraSwitch(
                    checked = checked.value,
                    onCheckedChange = { checked.value = it },
                )
            }
        }

        composeRule.onNode(androidx.compose.ui.test.hasClickAction()).performClick()
        assertTrue(checked.value)
    }

    @Test
    fun sonoraFloatingGlassMenu_anchorsNearTargetRectAndDismisses() {
        var dismissed = false
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.ui.theme.SonoraFloatingGlassMenu(
                    quickActions = listOf(
                        com.sipun.sonora.ui.theme.SonoraMenuQuickAction(
                            icon = Icons.Default.Star,
                            label = "Favorite",
                            onClick = {},
                        ),
                    ),
                    items = listOf(
                        com.sipun.sonora.ui.theme.SonoraMenuItem(
                            icon = Icons.Default.Album,
                            label = "Go to Album",
                            subtitle = "Night Drive",
                            onClick = {},
                        ),
                    ),
                    anchorRect = androidx.compose.ui.geometry.Rect(860f, 1400f, 960f, 1480f),
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithText("Go to Album").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) { dismissed }
        assertTrue(dismissed)
    }

    @Test
    fun immersiveLyricsList_rendersSyncedLinesAndSeeksOnTap() {
        var seekedMs = -1L
        val sampleLyrics = com.sipun.sonora.data.lyrics.Lyrics(
            synced = true,
            lines = listOf(
                com.sipun.sonora.data.lyrics.LyricsLine("First verse line", 0L),
                com.sipun.sonora.data.lyrics.LyricsLine("Second chorus line", 4_000L),
                com.sipun.sonora.data.lyrics.LyricsLine("Third bridge line", 8_000L),
            ),
        )
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.feature.lyrics.LyricsCard(
                    lyrics = sampleLyrics,
                    positionMs = 4_500L,
                    onSeek = { seekedMs = it },
                )
            }
        }

        composeRule.onNodeWithText("Second chorus line").assertIsDisplayed()
        composeRule.onNodeWithText("Third bridge line").performClick()
        assertEquals(8_000L, seekedMs)
    }

    @Test
    fun downloadProgressDialog_displaysPercentAndCancels() {
        var canceled = false
        val update = AppUpdate(
            tag = "v9.9",
            version = "9.9",
            name = "Sonora 9.9",
            notes = "Liquid glass updater",
            downloadUrl = "https://example.com/Sonora_v9.9.apk",
            fileName = "Sonora_v9.9.apk",
            size = 4 * 1024 * 1024L,
            digest = "sha256:" + "0".repeat(64),
            releaseDate = "Dec 30, 2026",
        )
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.ui.components.DownloadProgressDialog(
                    update = update,
                    appIcon = ImageBitmap(16, 16),
                    progress = com.sipun.sonora.core.update.DownloadProgress(
                        downloadedBytes = 2 * 1024 * 1024L,
                        totalBytes = 4 * 1024 * 1024L,
                        percent = 50,
                        isFinished = false,
                        isFailed = false,
                    ),
                    onCancel = { canceled = true },
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.update_download_percent, 50)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_cancel)).performClick()
        assertTrue(canceled)
    }

    @Test
    fun sonoraBackButton_overArtwork_invokesCallback() {
        var clicked = false
        composeRule.setContent {
            SonoraTheme {
                SonoraBackButton(
                    onClick = { clicked = true },
                    iconTint = Color.White,
                    overArtwork = true,
                )
            }
        }

        composeRule.onNodeWithContentDescription(context.getString(R.string.action_back)).performClick()
        assertTrue(clicked)
    }

    @Test
    fun audioInfoPill_rendersAllSegmentsOverGlass() {
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.feature.nowplaying.AudioInfoPill(
                    info = com.sipun.sonora.feature.nowplaying.AudioInfo(
                        bitrate = "304 kbps",
                        format = "M4A",
                        sampleRate = "44.1 kHz",
                    ),
                    overGlass = true,
                )
            }
        }

        composeRule.onNodeWithText("304 kbps").assertIsDisplayed()
        composeRule.onNodeWithText("M4A").assertIsDisplayed()
        composeRule.onNodeWithText("44.1 kHz").assertIsDisplayed()
    }

    @Test
    fun folderManagementDialog_rendersGlassOverlayWithDonePillAndCloses() {
        var dismissed = false
        composeRule.setContent {
            SonoraTheme {
                val backdrop = io.github.itshedimisawi.vitro.rememberGlassBackdrop()
                androidx.compose.runtime.CompositionLocalProvider(
                    com.sipun.sonora.ui.theme.LocalGlassBackdrop provides backdrop,
                    com.sipun.sonora.ui.theme.LocalInsideGlassBackdrop provides false,
                ) {
                    androidx.compose.foundation.layout.Box {
                        com.sipun.sonora.ui.theme.SonoraBackdropBox(backdrop = backdrop) {
                            Text("Settings backdrop")
                        }
                        com.sipun.sonora.feature.settings.FolderManagementDialog(
                            onDismiss = { dismissed = true },
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.settings_excluded_folders)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_done)).performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) { dismissed }
        assertTrue(dismissed)
    }

    @Test
    fun heroLiquidMorphShader_compilesAndBuildsRenderEffectOnApi33Plus() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val shader = android.graphics.RuntimeShader(
                com.sipun.sonora.feature.nowplaying.HERO_LIQUID_MORPH_AGSL,
            )
            val effect = com.sipun.sonora.feature.nowplaying.buildLiquidMorphRenderEffect(
                shader = shader,
                widthPx = 1080f,
                heightPx = 2400f,
                expandProgress = 0.5f,
                strength = 0.9f,
            )
            assertTrue(effect != null)
            val idleEffect = com.sipun.sonora.feature.nowplaying.buildLiquidMorphRenderEffect(
                shader = shader,
                widthPx = 1080f,
                heightPx = 2400f,
                expandProgress = 1f,
                strength = 0f,
            )
            assertTrue(idleEffect == null)
            val featherOnlyEffect = com.sipun.sonora.feature.nowplaying.buildLiquidMorphRenderEffect(
                shader = shader,
                widthPx = 1080f,
                heightPx = 1512f,
                expandProgress = 1f,
                strength = 0f,
                featherFraction = 0.24f,
            )
            assertTrue(featherOnlyEffect != null)
        }
        val target = com.sipun.sonora.feature.nowplaying.heroFrameTargetHeightDp(882f, 558f)
        assertTrue(target == 558f)
        val fallback = com.sipun.sonora.feature.nowplaying.heroFrameTargetHeightDp(882f, null)
        assertTrue(fallback > 540f && fallback < 570f)
        assertTrue(com.sipun.sonora.feature.nowplaying.heroDriftScale(4.2f) in 1f..1.04f)
    }

    @Test
    fun sonoraFloatingGlassMenu_executesOptionWhenOnDismissRemovesMenu() {
        val open = androidx.compose.runtime.mutableStateOf(true)
        var actionFired = false
        composeRule.setContent {
            SonoraTheme {
                val backdrop = io.github.itshedimisawi.vitro.rememberGlassBackdrop()
                androidx.compose.runtime.CompositionLocalProvider(
                    com.sipun.sonora.ui.theme.LocalGlassBackdrop provides backdrop,
                    com.sipun.sonora.ui.theme.LocalInsideGlassBackdrop provides false,
                ) {
                    androidx.compose.foundation.layout.Box {
                        com.sipun.sonora.ui.theme.SonoraBackdropBox(backdrop = backdrop) {
                            Text("List backdrop")
                        }
                        if (open.value) {
                            com.sipun.sonora.ui.theme.SonoraFloatingGlassMenu(
                                quickActions = emptyList(),
                                items = listOf(
                                    com.sipun.sonora.ui.theme.SonoraMenuItem(
                                        icon = Icons.Default.Album,
                                        label = "Open Album",
                                        onClick = { actionFired = true },
                                    ),
                                ),
                                onDismiss = { open.value = false },
                            )
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithText("Open Album").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) { !open.value }
        assertTrue(actionFired)
    }

    @Test
    fun sonoraFloatingGlassMenu_showsAllNowPlayingOptionsWithoutScrolling() {
        val labels = listOf(
            "Go to album",
            "Go to artist",
            "Set as ringtone",
            "Sleep timer",
            "Playback speed",
            "Equalizer",
            "Edit metadata",
            "Remove from library",
        )
        composeRule.setContent {
            SonoraTheme {
                val backdrop = io.github.itshedimisawi.vitro.rememberGlassBackdrop()
                androidx.compose.runtime.CompositionLocalProvider(
                    com.sipun.sonora.ui.theme.LocalGlassBackdrop provides backdrop,
                    com.sipun.sonora.ui.theme.LocalInsideGlassBackdrop provides false,
                ) {
                    androidx.compose.foundation.layout.Box {
                        com.sipun.sonora.ui.theme.SonoraBackdropBox(backdrop = backdrop) {
                            Text("Now playing backdrop")
                        }
                        com.sipun.sonora.ui.theme.SonoraFloatingGlassMenu(
                            quickActions = listOf(
                                com.sipun.sonora.ui.theme.SonoraMenuQuickAction(Icons.Default.Album, "Playlist") {},
                                com.sipun.sonora.ui.theme.SonoraMenuQuickAction(Icons.Default.Album, "Favorite") {},
                                com.sipun.sonora.ui.theme.SonoraMenuQuickAction(Icons.Default.Album, "Info") {},
                            ),
                            items = labels.mapIndexed { idx, label ->
                                com.sipun.sonora.ui.theme.SonoraMenuItem(
                                    icon = Icons.Default.Album,
                                    label = label,
                                    subtitle = if (idx < 2) "Subtitle $idx" else null,
                                    dividerAbove = idx == 2 || idx == 6 || idx == 7,
                                    destructive = idx == 7,
                                    onClick = {},
                                )
                            },
                            onDismiss = {},
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        labels.forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }
        assertTrue(com.sipun.sonora.ui.theme.floatingMenuMaxHeightDp(882f) == 798f)
        assertTrue(com.sipun.sonora.ui.theme.floatingMenuMaxHeightDp(200f) == 240f)
    }

    @Test
    fun songMoreButton_withSharedOverlayHost_invokesItemActionAndCloses() {
        val prefs = SonoraPreferences(context)
        val songA = com.sipun.sonora.domain.Song(
            id = 9101L,
            title = "Track A",
            artist = "Aria Sen",
            album = "Night Drive",
            durationMs = 180_000L,
            uri = "content://media/external/audio/media/9101",
        )
        val songB = songA.copy(id = 9102L, title = "Track B", album = "Lossless Sessions")
        var openedAlbum: String? = null
        composeRule.setContent {
            SonoraTheme {
                val overlayHost = androidx.compose.runtime.remember {
                    com.sipun.sonora.ui.theme.GlassOverlayHost()
                }
                androidx.compose.runtime.CompositionLocalProvider(
                    com.sipun.sonora.ui.theme.LocalGlassOverlayHost provides overlayHost,
                ) {
                    androidx.compose.foundation.layout.Box {
                        Column {
                            com.sipun.sonora.ui.components.SongMoreButton(
                                song = songA,
                                preferences = prefs,
                                onOpenAlbum = { openedAlbum = it },
                            )
                            com.sipun.sonora.ui.components.SongMoreButton(
                                song = songB,
                                preferences = prefs,
                            )
                        }
                        overlayHost.content?.invoke()
                    }
                }
            }
        }

        composeRule.onAllNodes(androidx.compose.ui.test.hasContentDescription(context.getString(R.string.more_options)))[0].performClick()
        composeRule.onNodeWithText(context.getString(R.string.open_album)).assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) { openedAlbum != null }
        assertEquals("Night Drive", openedAlbum)
    }

    @Test
    fun sonoraHostedGlassDialog_rendersAboveBackdropAndClosesViaButton() {
        val open = androidx.compose.runtime.mutableStateOf(true)
        composeRule.setContent {
            SonoraTheme {
                val backdrop = io.github.itshedimisawi.vitro.rememberGlassBackdrop()
                val overlayHost = androidx.compose.runtime.remember {
                    com.sipun.sonora.ui.theme.GlassOverlayHost()
                }
                androidx.compose.runtime.CompositionLocalProvider(
                    com.sipun.sonora.ui.theme.LocalGlassBackdrop provides backdrop,
                    com.sipun.sonora.ui.theme.LocalInsideGlassBackdrop provides false,
                    com.sipun.sonora.ui.theme.LocalGlassOverlayHost provides overlayHost,
                ) {
                    androidx.compose.foundation.layout.Box {
                        com.sipun.sonora.ui.theme.SonoraBackdropBox(backdrop = backdrop) {
                            Text("Underlying screen")
                        }
                        if (open.value) {
                            com.sipun.sonora.ui.theme.SonoraHostedGlassDialog(
                                onDismiss = { open.value = false },
                            ) {
                                Column {
                                    Text("Glass Info Title")
                                    ConcentricPillButton(
                                        onClick = { open.value = false },
                                    ) {
                                        Text(context.getString(R.string.action_close))
                                    }
                                }
                            }
                        }
                        overlayHost.content?.invoke()
                    }
                }
            }
        }

        composeRule.onNodeWithText("Glass Info Title").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_close)).performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) { !open.value }
    }

    @Test
    fun glassLyricsHeader_omitsRetryAndHandlesFavoriteAndClose() {
        var toggledFavorite = false
        var closed = false
        val song = com.sipun.sonora.domain.Song(
            id = 42L,
            title = "Velvet Static",
            artist = "The Glass Trio",
            album = "Night Drive",
            durationMs = 195_000L,
            uri = "content://media/external/audio/media/42",
        )
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.feature.lyrics.GlassLyricsHeaderRow(
                    song = song,
                    artworkData = null,
                    favorite = false,
                    onToggleFavorite = { toggledFavorite = true },
                    onClose = { closed = true },
                )
            }
        }

        composeRule.onNodeWithText("Velvet Static").assertIsDisplayed()
        composeRule.onNodeWithText("The Glass Trio").assertIsDisplayed()
        composeRule.onAllNodes(
            androidx.compose.ui.test.hasContentDescription(context.getString(R.string.lyrics_retry)),
        ).assertCountEquals(0)
        composeRule.onNodeWithContentDescription(context.getString(R.string.action_quick_favorite)).performClick()
        composeRule.onNodeWithContentDescription(context.getString(R.string.action_close)).performClick()
        assertTrue(toggledFavorite)
        assertTrue(closed)
    }

    @Test
    fun glassImmersiveLyricsList_rendersLinesAndSeeksOnTap() {
        var seekedMs = -1L
        val sampleLyrics = com.sipun.sonora.data.lyrics.Lyrics(
            synced = true,
            lines = listOf(
                com.sipun.sonora.data.lyrics.LyricsLine("Iss se zyada tujhe aur", 0L),
                com.sipun.sonora.data.lyrics.LyricsLine("chahoon toh kya", 3_500L),
                com.sipun.sonora.data.lyrics.LyricsLine("Bas saare gham mein jaana", 7_000L),
            ),
        )
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.feature.lyrics.ImmersiveLyricsList(
                    lyrics = sampleLyrics,
                    positionMs = 4_800L,
                    isPlaying = false,
                    onSeek = { seekedMs = it },
                )
            }
        }

        composeRule.onNodeWithText("chahoon toh kya").assertIsDisplayed()
        composeRule.onNodeWithText("Bas saare gham mein jaana").performClick()
        assertEquals(7_000L, seekedMs)
    }

    @Test
    fun queueDialog_rendersInsideGlassOverlayHostAndCloses() {
        val open = androidx.compose.runtime.mutableStateOf(true)
        val song = com.sipun.sonora.domain.Song(
            id = 77L,
            title = "Midnight Echo",
            artist = "Aria",
            album = "Neon",
            durationMs = 180_000L,
            uri = "content://media/external/audio/media/77",
        )
        composeRule.setContent {
            SonoraTheme {
                val backdrop = io.github.itshedimisawi.vitro.rememberGlassBackdrop()
                val overlayHost = androidx.compose.runtime.remember {
                    com.sipun.sonora.ui.theme.GlassOverlayHost()
                }
                androidx.compose.runtime.CompositionLocalProvider(
                    com.sipun.sonora.ui.theme.LocalGlassBackdrop provides backdrop,
                    com.sipun.sonora.ui.theme.LocalInsideGlassBackdrop provides false,
                    com.sipun.sonora.ui.theme.LocalGlassOverlayHost provides overlayHost,
                ) {
                    androidx.compose.foundation.layout.Box {
                        com.sipun.sonora.ui.theme.SonoraBackdropBox(backdrop = backdrop) {
                            Text("Now playing host")
                        }
                        if (open.value) {
                            com.sipun.sonora.feature.nowplaying.QueueDialog(
                                queue = listOf(song),
                                currentIndex = 0,
                                onSelect = {},
                                onRemove = {},
                                onClear = {},
                                onDismiss = { open.value = false },
                            )
                        }
                        overlayHost.content?.invoke()
                    }
                }
            }
        }

        composeRule.onNodeWithText("Midnight Echo").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_close)).performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) { !open.value }
    }

    @Test
    fun crossfadeSelector_reportsIntegerSecondsCleanly() {
        val selected = androidx.compose.runtime.mutableIntStateOf(4)
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.feature.settings.CrossfadeSelector(
                    seconds = selected.intValue,
                    onSecondsChange = { selected.intValue = it },
                )
            }
        }

        composeRule.onNodeWithText("4 seconds").assertIsDisplayed()
        composeRule.onNodeWithText("1 s").assertIsDisplayed()
        composeRule.onNodeWithText("12 s").assertIsDisplayed()
    }

    @Test
    fun nonDismissibleGlassDialog_absorbsBackWithoutCallingDismiss() {
        var dismissed = false
        var parentBackHandled = false
        composeRule.setContent {
            SonoraTheme {
                androidx.activity.compose.BackHandler(enabled = true) {
                    parentBackHandled = true
                }
                com.sipun.sonora.ui.theme.SonoraGlassDialogOverlay(
                    onDismiss = { dismissed = true },
                    dismissOnBackdropClick = false,
                ) {
                    Text("Saving changes")
                }
            }
        }

        composeRule.onNodeWithText("Saving changes").assertIsDisplayed()
        androidx.test.espresso.Espresso.pressBack()
        composeRule.waitForIdle()
        assertTrue(!dismissed)
        assertTrue(!parentBackHandled)
    }

    @Test
    fun collectionDetailScreen_hasCleanHeaderGapAndGroupedSongs() {
        val sampleSongs = listOf(
            com.sipun.sonora.domain.Song(
                id = 8001L,
                title = "Ek Ladki Ko Dekha",
                artist = "Kumar Sanu",
                album = "1942 A Love Story",
                durationMs = 260_000L,
                uri = "content://media/external/audio/media/8001",
            ),
        )
        var controller: com.sipun.sonora.player.PlayerController? = null
        androidx.test.platform.app.InstrumentationRegistry
            .getInstrumentation()
            .runOnMainSync {
                controller = com.sipun.sonora.player.PlayerController(context)
            }
        val activeController = controller ?: error("PlayerController init failed")
        val prefs = SonoraPreferences(context)
        try {
            composeRule.setContent {
                SonoraTheme {
                    com.sipun.sonora.ui.components.CollectionDetailScreen(
                        topBarTitle = "Album",
                        emptyText = "Empty",
                        heroTitle = "1942 A Love Story",
                        heroMeta = "Kumar Sanu  •  1 song",
                        circularArtwork = false,
                        artworkContentDescription = "Album artwork",
                        songs = sampleSongs,
                        sortedSongs = sampleSongs,
                        isLoading = false,
                        currentSongId = 8001L,
                        isPlaying = false,
                        sortScope = com.sipun.sonora.feature.sorting.SongSortScope.ALBUM,
                        sortOption = com.sipun.sonora.feature.sorting.SongSortOption.TITLE_ASC,
                        onSortOptionSelected = {},
                        trackSubtitle = { it.artist },
                        trackActions = com.sipun.sonora.ui.components.SongActionConfig(showAlbum = false),
                        preferences = prefs,
                        playerController = activeController,
                        onBack = {},
                        onOpenNowPlaying = {},
                    )
                }
            }

            composeRule.waitForIdle()
            val backBounds = composeRule.onNodeWithContentDescription(
                context.getString(R.string.action_back),
            ).fetchSemanticsNode().boundsInRoot
            val titleBounds = composeRule.onNodeWithText("Album")
                .fetchSemanticsNode().boundsInRoot
            val gapPx = titleBounds.left - backBounds.right
            val minGapPx = 12f * composeRule.density.density
            assertTrue("Expected header gap >= 12dp ($minGapPx px), got $gapPx px", gapPx >= minGapPx)

            composeRule.onNodeWithText("1942 A Love Story").assertIsDisplayed()
            composeRule.onNodeWithText("Kumar Sanu  •  1 song").assertIsDisplayed()
            composeRule.onNodeWithText(context.getString(R.string.playback_play)).assertIsDisplayed()
            composeRule.onNodeWithText(context.getString(R.string.playback_shuffle)).assertIsDisplayed()
            composeRule.onNodeWithText("Ek Ladki Ko Dekha").assertIsDisplayed()
        } finally {
            androidx.test.platform.app.InstrumentationRegistry
                .getInstrumentation()
                .runOnMainSync { activeController.release() }
        }
    }

    @Test
    fun favoriteQuickAction_triggersLottieBurstOnceAndDismisses() {
        val open = androidx.compose.runtime.mutableStateOf(true)
        var toggleCount = 0
        composeRule.setContent {
            SonoraTheme {
                val backdrop = io.github.itshedimisawi.vitro.rememberGlassBackdrop()
                androidx.compose.runtime.CompositionLocalProvider(
                    com.sipun.sonora.ui.theme.LocalGlassBackdrop provides backdrop,
                    com.sipun.sonora.ui.theme.LocalInsideGlassBackdrop provides false,
                ) {
                    androidx.compose.foundation.layout.Box {
                        com.sipun.sonora.ui.theme.SonoraBackdropBox(backdrop = backdrop) {
                            Text("Backdrop")
                        }
                        if (open.value) {
                            com.sipun.sonora.ui.theme.SonoraFloatingGlassMenu(
                                quickActions = listOf(
                                    com.sipun.sonora.ui.theme.SonoraMenuQuickAction(
                                        icon = Icons.Default.Album,
                                        label = "Favorite",
                                        active = false,
                                        favoriteLottie = true,
                                        onClick = { toggleCount += 1 },
                                    ),
                                ),
                                items = emptyList(),
                                onDismiss = { open.value = false },
                            )
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithText("Favorite").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) { toggleCount == 1 }
        composeRule.mainClock.advanceTimeBy(1_600L)
        composeRule.waitUntil(timeoutMillis = 5_000L) { !open.value }
        assertTrue("Expected single favorite toggle, got $toggleCount", toggleCount == 1)
    }

    @Test
    fun songSortButton_usesFloatingGlassMenuAcrossScopes() {
        var selected: com.sipun.sonora.feature.sorting.SongSortOption? = null
        composeRule.setContent {
            SonoraTheme {
                val overlayHost = androidx.compose.runtime.remember {
                    com.sipun.sonora.ui.theme.GlassOverlayHost()
                }
                androidx.compose.runtime.CompositionLocalProvider(
                    com.sipun.sonora.ui.theme.LocalGlassOverlayHost provides overlayHost,
                ) {
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                        com.sipun.sonora.ui.components.SongSortButton(
                            scope = com.sipun.sonora.feature.sorting.SongSortScope.ALBUM,
                            currentOption = com.sipun.sonora.feature.sorting.SongSortOption.TITLE_ASC,
                            onOptionSelected = { selected = it },
                        )
                        overlayHost.content?.invoke()
                    }
                }
            }
        }

        composeRule.onNodeWithContentDescription(context.getString(R.string.sort_songs)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.sort_by)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.sort_recently_added)).performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            selected == com.sipun.sonora.feature.sorting.SongSortOption.RECENTLY_ADDED
        }
        assertTrue(selected == com.sipun.sonora.feature.sorting.SongSortOption.RECENTLY_ADDED)
    }

    @Test
    fun songInfoDialog_displaysGroupedStatsAudioAndCopyablePath() {
        var dismissed = false
        val details = com.sipun.sonora.data.media.SongTechnicalDetails(
            format = "FLAC",
            encodingType = "libFLAC 1.4.3",
            sampleRateHz = 44_100,
            channels = 2,
            bitsPerSample = 24,
            bitRateKbps = 943,
            isVariableBitRate = true,
            isLossless = true,
            fileSizeBytes = 28 * 1024 * 1024L,
            dateAddedSeconds = 1_766_900_000L,
            filePath = "/storage/emulated/0/Music/Paper Lanterns.flac",
            albumArtist = "The Glass Trio",
            genre = "Ambient",
            year = 2026,
            track = 1,
            disc = 1,
            composer = "",
            lyricsStatus = "Embedded · Synced",
            replayGain = com.sipun.sonora.data.media.ReplayGainInfo(
                trackGainDb = -7.4f,
                albumGainDb = -6.2f,
            ),
            artworks = listOf(
                com.sipun.sonora.data.media.ArtworkSlotInfo(3, 1200, 1200, 412_000, "image/jpeg", byteArrayOf(1)),
                com.sipun.sonora.data.media.ArtworkSlotInfo(4, 1200, 1200, 296_000, "image/jpeg", byteArrayOf(2)),
            ),
        )
        val song = com.sipun.sonora.domain.Song(
            id = 42L,
            title = "Paper Lanterns",
            artist = "The Glass Trio",
            album = "Lossless Sessions",
            durationMs = 252_000L,
            uri = "content://media/external/audio/media/42",
        )
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.ui.components.SongInfoDialog(
                    song = song,
                    onDismiss = { dismissed = true },
                    initialDetails = details,
                )
            }
        }

        composeRule.onNodeWithText("Paper Lanterns").assertIsDisplayed()
        composeRule.onNodeWithText("28.0 MB").assertIsDisplayed()
        composeRule.onNodeWithText("943 kbps").assertIsDisplayed()
        composeRule.onNodeWithText("FLAC • Lossless").assertIsDisplayed()
        composeRule.onNodeWithText("-7.4 / -6.2 dB").assertIsDisplayed()
        composeRule.onNodeWithText("Embedded · Synced").assertIsDisplayed()
        composeRule.onNodeWithText("2 slots • 1200×1200").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_close)).performClick()
        assertTrue(dismissed)
    }

    @Test
    fun playbackSettings_replayGainModeAndAutoEmbedLyrics() {
        var mode = com.sipun.sonora.data.media.ReplayGainMode.TRACK
        var autoEmbed = false
        composeRule.setContent {
            SonoraTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    com.sipun.sonora.feature.settings.PlaybackSettingsSection(
                        darkTheme = true,
                        resumePlayback = false,
                        onResumePlaybackChange = {},
                        gaplessPlayback = true,
                        onGaplessPlaybackChange = {},
                        crossfadeSeconds = 0,
                        onCrossfadeChange = {},
                        normalizeVolume = true,
                        onNormalizeVolumeChange = {},
                        keepScreenAwake = false,
                        onKeepScreenAwakeChange = {},
                        replayGainMode = mode,
                        onReplayGainModeChange = { mode = it },
                        replayGainPreampDb = 1.5f,
                        onReplayGainPreampChange = {},
                        autoEmbedLyrics = autoEmbed,
                        onAutoEmbedLyricsChange = { autoEmbed = it },
                    )
                }
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.replaygain_album)).performScrollTo().performClick()
        assertTrue(mode == com.sipun.sonora.data.media.ReplayGainMode.ALBUM)
        composeRule.onNodeWithText("+1.5 dB").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_auto_embed_lyrics)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun glassLyricsHeader_showsEmbedButtonAndTriggersCallback() {
        var embeddedClicked = false
        val song = com.sipun.sonora.domain.Song(
            id = 7L,
            title = "Ocean Echoes",
            artist = "Aria Sen",
            album = "Night Drive",
            durationMs = 180_000L,
            uri = "content://media/external/audio/media/7",
        )
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.feature.lyrics.GlassLyricsHeaderRow(
                    song = song,
                    artworkData = null,
                    favorite = false,
                    onToggleFavorite = {},
                    onClose = {},
                    lyricsEmbedded = false,
                    onEmbedLyrics = { embeddedClicked = true },
                )
            }
        }

        composeRule.onNodeWithContentDescription(context.getString(R.string.lyrics_embed)).performClick()
        assertTrue(embeddedClicked)
    }

    @Test
    fun songIndexRail_dragShowsTeardropPopupAndJumpsToSection() {
        val buckets = listOf(
            com.sipun.sonora.ui.components.SongIndexBucket("A", firstIndex = 0, count = 4),
            com.sipun.sonora.ui.components.SongIndexBucket("K", firstIndex = 4, count = 4),
            com.sipun.sonora.ui.components.SongIndexBucket("M", firstIndex = 8, count = 4),
            com.sipun.sonora.ui.components.SongIndexBucket("Z", firstIndex = 12, count = 4),
        )
        var lastJump = -1
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.ui.components.SongIndexRail(
                    songCount = 16,
                    buckets = buckets,
                    firstVisibleSongIndex = 0,
                    onJumpToSongIndex = { lastJump = it },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        composeRule.onNodeWithTag("song_index_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("song_index_rail").performTouchInput {
            down(androidx.compose.ui.geometry.Offset(centerX, height * 0.9f))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("song_index_popup").assertIsDisplayed()
        assertEquals(12, lastJump)

        composeRule.onNodeWithTag("song_index_rail").performTouchInput {
            moveTo(androidx.compose.ui.geometry.Offset(centerX, height * 0.35f))
        }
        composeRule.waitForIdle()
        assertEquals(4, lastJump)

        composeRule.onNodeWithTag("song_index_rail").performTouchInput { up() }
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithTag("song_index_popup").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun songIndexRail_recentSortShowsPlainThumbWithoutTeardropPopup() {
        var lastJump = -1
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.ui.components.SongIndexRail(
                    songCount = 20,
                    buckets = emptyList(),
                    firstVisibleSongIndex = 0,
                    onJumpToSongIndex = { lastJump = it },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        composeRule.onNodeWithTag("song_scroll_thumb_rail").assertIsDisplayed()
        composeRule.onAllNodesWithTag("song_index_rail").assertCountEquals(0)
        composeRule.onNodeWithTag("song_scroll_thumb_rail").performTouchInput {
            down(androidx.compose.ui.geometry.Offset(centerX, height * 0.5f))
        }
        composeRule.waitForIdle()
        assertTrue(lastJump in 8..12)
        composeRule.onAllNodesWithTag("song_index_popup").assertCountEquals(0)
        composeRule.onNodeWithTag("song_scroll_thumb_rail").performTouchInput { up() }
    }

    @Test
    fun songIndexRail_hidesWhenSongCountBelowMinimum() {
        val buckets = listOf(
            com.sipun.sonora.ui.components.SongIndexBucket("A", 0, 2),
            com.sipun.sonora.ui.components.SongIndexBucket("B", 2, 2),
            com.sipun.sonora.ui.components.SongIndexBucket("C", 4, 2),
        )
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.ui.components.SongIndexRail(
                    songCount = 6,
                    buckets = buckets,
                    firstVisibleSongIndex = 0,
                    onJumpToSongIndex = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        composeRule.onAllNodesWithTag("song_index_rail").assertCountEquals(0)
        composeRule.onAllNodesWithTag("song_scroll_thumb_rail").assertCountEquals(0)
    }

    @Test
    fun songIndexRail_nonGlassFallbackDisplaysPopup() {
        val buckets = listOf(
            com.sipun.sonora.ui.components.SongIndexBucket("A", 0, 4),
            com.sipun.sonora.ui.components.SongIndexBucket("B", 4, 4),
            com.sipun.sonora.ui.components.SongIndexBucket("C", 8, 4),
        )
        composeRule.setContent {
            SonoraTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.sipun.sonora.ui.theme.LocalLiquidGlassEnabled provides false,
                ) {
                    com.sipun.sonora.ui.components.SongIndexRail(
                        songCount = 12,
                        buckets = buckets,
                        firstVisibleSongIndex = 0,
                        onJumpToSongIndex = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        composeRule.onNodeWithTag("song_index_rail").performTouchInput {
            down(androidx.compose.ui.geometry.Offset(centerX, height * 0.5f))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("song_index_popup").assertIsDisplayed()
        composeRule.onNodeWithTag("song_index_rail").performTouchInput { up() }
    }

    @Test
    fun audioInfoPill_displaysAllFourAlacSegmentsWithoutTruncation() {
        composeRule.setContent {
            SonoraTheme {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    com.sipun.sonora.feature.nowplaying.AudioInfoPill(
                        info = com.sipun.sonora.feature.nowplaying.AudioInfo(
                            bitrate = "1617 kbps",
                            format = "ALAC",
                            sampleRate = "44.1 kHz",
                            bitDepthLabel = "24-bit",
                        ),
                    )
                }
            }
        }

        composeRule.onNodeWithText("1617 kbps").assertIsDisplayed()
        composeRule.onNodeWithText("ALAC").assertIsDisplayed()
        composeRule.onNodeWithText("44.1 kHz").assertIsDisplayed()
        composeRule.onNodeWithText("24-bit").assertIsDisplayed()
    }

    @Test
    fun songInfoDialog_usesAlacLabelFallbackDurationAndBitDepth() {
        val details = com.sipun.sonora.data.media.SongTechnicalDetails(
            format = "MP4",
            encodingType = "Apple Lossless",
            sampleRateHz = 44_100,
            channels = 2,
            bitsPerSample = 16,
            bitRateKbps = 1617,
            isVariableBitRate = false,
            isLossless = true,
            fileSizeBytes = 34 * 1024 * 1024L,
            dateAddedSeconds = 1_766_900_000L,
            filePath = "/storage/emulated/0/Music/English/Demons.m4a",
            albumArtist = "Imagine Dragons",
            genre = "Rock",
            year = 2012,
            track = 4,
            disc = 1,
            composer = "",
            lyricsStatus = "Embedded · Synced",
            replayGain = com.sipun.sonora.data.media.ReplayGainInfo(),
            artworks = emptyList(),
            durationMs = 177_000L,
        )
        val song = com.sipun.sonora.domain.Song(
            id = 99L,
            title = "Demons",
            artist = "Imagine Dragons",
            album = "Night Visions",
            durationMs = 0L,
            uri = "content://media/external/audio/media/99",
        )
        composeRule.setContent {
            SonoraTheme {
                com.sipun.sonora.ui.components.SongInfoDialog(
                    song = song,
                    onDismiss = {},
                    initialDetails = details,
                    fallbackBitDepth = 24,
                )
            }
        }

        composeRule.onNodeWithText("ALAC").assertIsDisplayed()
        composeRule.onNodeWithText("ALAC • Lossless").assertIsDisplayed()
        composeRule.onNodeWithText("24-bit • 44.1 kHz").assertIsDisplayed()
        composeRule.onNodeWithText("2:57").assertIsDisplayed()
    }
}

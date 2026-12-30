package com.sipun.sonora

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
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
}

package com.sipun.sonora

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sipun.sonora.data.preferences.AppTheme
import com.sipun.sonora.data.preferences.OnboardingPreferences
import com.sipun.sonora.data.preferences.SonoraPreferences
import com.sipun.sonora.data.preferences.ThemePreferences
import com.sipun.sonora.domain.Song
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SonoraPreferencesInstrumentedTest {

    private lateinit var preferences: SonoraPreferences
    private lateinit var themePreferences: ThemePreferences
    private lateinit var onboardingPreferences: OnboardingPreferences

    private val createdPlaylistIds = mutableListOf<String>()
    private val testFavoriteId = -999_001L
    private val testExcludedFolder = "/storage/emulated/0/Music/__SonoraTestFolder__"

    private val context by lazy { InstrumentationRegistry.getInstrumentation().targetContext }
    private var savedPrefsSnapshot: Map<String, Any?> = emptyMap()
    private var savedOnboardingSnapshot: Map<String, Any?> = emptyMap()
    private var savedTheme: AppTheme = AppTheme.SYSTEM
    private var savedPureBlack: Boolean = false
    private var savedLiquidGlass: Boolean = true
    private var savedGlassTint: Float = 0.42f
    private var savedAnimatedArt: Boolean = true
    private var savedFullScreenArt: Boolean = true
    private var savedPaintCover: Boolean = true
    private var savedSpeed: Float = 1f
    private var savedCrossfade: Int = 2
    private var savedResume: Boolean = false
    private var savedKeepAwake: Boolean = false
    private var hadTestFavorite: Boolean = false
    private var hadTestFolder: Boolean = false

    @Before
    fun setUp() {
        val appPrefs = context.getSharedPreferences("sonora_preferences", android.content.Context.MODE_PRIVATE)
        val onboardingPrefs = context.getSharedPreferences("sonora_onboarding", android.content.Context.MODE_PRIVATE)
        savedPrefsSnapshot = appPrefs.all.toMap()
        savedOnboardingSnapshot = onboardingPrefs.all.toMap()

        preferences = SonoraPreferences(context)
        themePreferences = ThemePreferences.from(context)
        onboardingPreferences = OnboardingPreferences(context)

        savedTheme = themePreferences.theme.value
        savedPureBlack = themePreferences.pureBlack.value
        savedLiquidGlass = themePreferences.liquidGlass.value
        savedGlassTint = themePreferences.glassTint.value
        savedAnimatedArt = themePreferences.animatedAlbumArt.value
        savedFullScreenArt = themePreferences.fullScreenAlbumArt.value
        savedPaintCover = themePreferences.paintEveryCover.value
        savedSpeed = preferences.playbackSpeed()
        savedCrossfade = preferences.crossfadeSeconds()
        savedResume = preferences.resumePlayback()
        savedKeepAwake = preferences.keepScreenAwake()
        hadTestFavorite = testFavoriteId in preferences.favoriteIds()
        hadTestFolder = testExcludedFolder in preferences.excludedFolders()
    }

    @After
    fun tearDown() {
        createdPlaylistIds.forEach { preferences.deletePlaylist(it) }
        if ((testFavoriteId in preferences.favoriteIds()) != hadTestFavorite) {
            preferences.toggleFavorite(testFavoriteId)
        }
        if (!hadTestFolder) {
            preferences.removeExcludedFolder(testExcludedFolder)
        }
        preferences.setPlaybackSpeed(savedSpeed)
        preferences.setCrossfadeSeconds(savedCrossfade)
        preferences.setResumePlayback(savedResume)
        preferences.setKeepScreenAwake(savedKeepAwake)
        themePreferences.setTheme(savedTheme)
        themePreferences.setPureBlack(savedPureBlack)
        themePreferences.setLiquidGlass(savedLiquidGlass)
        themePreferences.setGlassTint(savedGlassTint)
        themePreferences.setAnimatedAlbumArt(savedAnimatedArt)
        themePreferences.setFullScreenAlbumArt(savedFullScreenArt)
        themePreferences.setPaintEveryCover(savedPaintCover)

        restorePrefs("sonora_preferences", savedPrefsSnapshot)
        restorePrefs("sonora_onboarding", savedOnboardingSnapshot)
    }

    @Suppress("UNCHECKED_CAST")
    private fun restorePrefs(name: String, snapshot: Map<String, *>) {
        context.getSharedPreferences(name, android.content.Context.MODE_PRIVATE).edit().apply {
            clear()
            snapshot.forEach { (key, value) ->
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
    fun playlistCreation_rejectsBlankAndCaseInsensitiveDuplicates() {
        val uniqueName = "Sonora Test Mix ${System.currentTimeMillis()}"
        assertNull(preferences.createPlaylist("   "))

        val created = preferences.createPlaylist(uniqueName)
        assertNotNull(created)
        created?.let { createdPlaylistIds += it.id }

        assertNull(preferences.createPlaylist(uniqueName.uppercase()))

        preferences.addToPlaylist(created!!.id, 101L)
        preferences.addToPlaylist(created.id, 101L)
        val updated = preferences.playlistsFlow.value.first { it.id == created.id }
        assertEquals(listOf(101L), updated.songIds)

        preferences.removeFromPlaylist(created.id, 101L)
        val afterRemove = preferences.playlistsFlow.value.first { it.id == created.id }
        assertTrue(afterRemove.songIds.isEmpty())
    }

    @Test
    fun excludedFolders_ignoresRootPathsAndTracksCustomFolders() {
        preferences.addExcludedFolder("/")
        preferences.addExcludedFolder("/storage/emulated/0")
        assertFalse("/" in preferences.excludedFoldersFlow.value)
        assertFalse("/storage/emulated/0" in preferences.excludedFoldersFlow.value)

        preferences.addExcludedFolder(testExcludedFolder)
        assertTrue(testExcludedFolder in preferences.excludedFoldersFlow.value)

        preferences.removeExcludedFolder(testExcludedFolder)
        assertFalse(testExcludedFolder in preferences.excludedFoldersFlow.value)
    }

    @Test
    fun playbackSettings_clampValuesAndUpdateReactiveFlows() {
        preferences.setPlaybackSpeed(5.0f)
        assertEquals(3.0f, preferences.playbackSpeedFlow.value, 0.001f)
        preferences.setPlaybackSpeed(0.1f)
        assertEquals(0.25f, preferences.playbackSpeedFlow.value, 0.001f)

        preferences.setCrossfadeSeconds(99)
        assertEquals(12, preferences.crossfadeSecondsFlow.value)
        preferences.setCrossfadeSeconds(-5)
        assertEquals(0, preferences.crossfadeSecondsFlow.value)

        preferences.setKeepScreenAwake(true)
        assertTrue(preferences.keepScreenAwakeFlow.value)

        val testSong = Song(
            id = testFavoriteId,
            title = "Test Track",
            artist = "Test Artist",
            album = "Test Album",
            durationMs = 200_000L,
            uri = "content://media/external/audio/media/999001",
        )
        preferences.saveLastPlayed(
            testSong,
            positionMs = 45_000L,
            durationMs = 200_000L,
            isPlaying = true
        )
        preferences.savePlaybackPosition(
            testSong.id,
            positionMs = 60_000L,
            durationMs = 200_000L,
            isPlaying = false
        )
        assertEquals(60_000L, preferences.lastPlayedPositionMs(testSong.id))
        assertFalse(preferences.isPlaying())
    }

    @Test
    fun playlistIds_areUniqueWhenCreatedBackToBack() {
        val stamp = System.currentTimeMillis()
        val first = preferences.createPlaylist("Unique A $stamp")!!
        val second = preferences.createPlaylist("Unique B $stamp")!!
        createdPlaylistIds += first.id
        createdPlaylistIds += second.id
        assertTrue(first.id != second.id)
    }

    @Test
    fun saveLastPlayed_prunesOldPositionKeys() {
        val prefs = context.getSharedPreferences("sonora_preferences", android.content.Context.MODE_PRIVATE)
        prefs.edit().putLong("last_played_position_777001", 12_345L).commit()
        val song = Song(
            id = testFavoriteId,
            title = "Prune Check",
            artist = "Artist",
            album = "Album",
            durationMs = 180_000L,
            uri = "content://media/external/audio/media/999002",
        )
        preferences.saveLastPlayed(song, positionMs = 5_000L, durationMs = 180_000L)
        assertFalse(prefs.contains("last_played_position_777001"))
    }

    @Test
    fun themeAndOnboardingPreferences_persistIndependentFlags() {
        themePreferences.setTheme(AppTheme.LIGHT)
        themePreferences.setPureBlack(true)
        assertEquals(AppTheme.LIGHT, themePreferences.theme.value)
        assertTrue(themePreferences.pureBlack.value)

        onboardingPreferences.setBatteryOptimizationPrompted()
        assertTrue(onboardingPreferences.hasPromptedBatteryOptimization())
    }

    @Test
    fun glassAndNowPlayingPreferences_persistAndClampTint() {
        themePreferences.setLiquidGlass(false)
        themePreferences.setGlassTint(2.5f)
        assertFalse(themePreferences.liquidGlass.value)
        assertEquals(1f, themePreferences.glassTint.value, 0.001f)

        themePreferences.setGlassTint(-0.5f)
        assertEquals(0f, themePreferences.glassTint.value, 0.001f)

        themePreferences.setAnimatedAlbumArt(false)
        themePreferences.setFullScreenAlbumArt(false)
        themePreferences.setPaintEveryCover(false)
        assertFalse(themePreferences.animatedAlbumArt.value)
        assertFalse(themePreferences.fullScreenAlbumArt.value)
        assertFalse(themePreferences.paintEveryCover.value)
    }
}

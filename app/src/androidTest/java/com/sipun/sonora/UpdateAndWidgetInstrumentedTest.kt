package com.sipun.sonora

import android.content.Context
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sipun.sonora.core.update.AppUpdate
import com.sipun.sonora.core.update.PendingUpdateStore
import com.sipun.sonora.core.update.UpdateVerifier
import com.sipun.sonora.navigation.SonoraRoute
import com.sipun.sonora.widget.SonoraWidgetProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.MessageDigest

@RunWith(AndroidJUnit4::class)
class UpdateAndWidgetInstrumentedTest {
    private val context by lazy { InstrumentationRegistry.getInstrumentation().targetContext }
    private var savedUpdatePrefs: Map<String, Any?> = emptyMap()

    @Before
    fun setUp() {
        val prefs = context.getSharedPreferences("app_updates", Context.MODE_PRIVATE)
        savedUpdatePrefs = prefs.all.toMap()
        prefs.edit().clear().commit()
    }

    @After
    fun tearDown() {
        @Suppress("UNCHECKED_CAST")
        context.getSharedPreferences("app_updates", Context.MODE_PRIVATE).edit().apply {
            clear()
            savedUpdatePrefs.forEach { (key, value) ->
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
    fun pendingUpdateStore_roundTripsAndRejectsMissingSha256Prefix() {
        val store = PendingUpdateStore()
        val digest = "sha256:" + "a".repeat(64)
        val update = AppUpdate(
            tag = "v9.9",
            version = "9.9",
            name = "Sonora 9.9",
            notes = "Test notes",
            downloadUrl = "https://example.com/Sonora_v9.9.apk",
            fileName = "Sonora_v9.9.apk",
            size = 1024L,
            digest = digest,
            releaseDate = "Dec 30, 2026",
        )

        store.save(context, update)
        val loaded = store.get(context)
        assertNotNull(loaded)
        assertEquals("9.9", loaded?.version)
        assertFalse(store.wasNotified(context, "v9.9"))
        store.markNotified(context, "v9.9")
        assertTrue(store.wasNotified(context, "v9.9"))

        assertFalse(store.isAwaitingInstallPermission(context))
        store.setAwaitingInstallPermission(context, true)
        assertTrue(store.isAwaitingInstallPermission(context))

        assertTrue(store.shouldAutoCheck(context, nowMs = 1_000L, minIntervalMs = 120_000L))
        store.markAutoChecked(context, nowMs = 1_000L)
        assertFalse(store.shouldAutoCheck(context, nowMs = 60_000L, minIntervalMs = 120_000L))
        assertTrue(store.shouldAutoCheck(context, nowMs = 121_000L, minIntervalMs = 120_000L))

        context.getSharedPreferences("app_updates", Context.MODE_PRIVATE)
            .edit().putString("pending_digest", "md5:1234").commit()
        assertNull(store.get(context))

        store.clear(context)
        assertNull(store.get(context))
        assertFalse(store.isAwaitingInstallPermission(context))
    }

    @Test
    fun updateManager_cleanupObsoleteFiles_keepsActiveApkAndDeletesInstalledOrStale() {
        val updatesDir = File(context.filesDir, "updates").apply { mkdirs() }
        val activeApk = File(updatesDir, "Sonora_v9.9.apk").apply { writeText("active") }
        val activePart = File(updatesDir, "Sonora_v9.9.apk.part").apply { writeText("partial") }
        val staleApk = File(updatesDir, "Sonora_v1.0.apk").apply { writeText("old") }
        try {
            val update = AppUpdate(
                tag = "v9.9",
                version = "9.9",
                name = "Sonora 9.9",
                notes = "Test",
                downloadUrl = "https://example.com/Sonora_v9.9.apk",
                fileName = "Sonora_v9.9.apk",
                size = 6L,
                digest = "sha256:" + "b".repeat(64),
                releaseDate = "Dec 31, 2026",
            )
            com.sipun.sonora.core.update.UpdateManager.savePendingUpdate(context, update)
            com.sipun.sonora.core.update.UpdateManager.cleanupObsoleteFiles(context)
            assertTrue(activeApk.exists())
            assertTrue(activePart.exists())
            assertFalse(staleApk.exists())

            com.sipun.sonora.core.update.UpdateManager.clearPendingUpdate(context)
            com.sipun.sonora.core.update.UpdateManager.cleanupObsoleteFiles(context)
            assertFalse(activeApk.exists())
            assertFalse(activePart.exists())
            assertFalse(updatesDir.exists())
        } finally {
            updatesDir.deleteRecursively()
        }
    }

    @Test
    fun updateVerifier_verifiesFileOnDevice() {
        val temp = File.createTempFile("sonora-verify-", ".apk", context.cacheDir)
        try {
            val payload = "sonora-android-verify".toByteArray()
            temp.writeBytes(payload)
            val hash = MessageDigest.getInstance("SHA-256")
                .digest(payload)
                .joinToString("") { "%02x".format(it) }
            assertTrue(UpdateVerifier.verifyDigest(temp, "sha256:$hash"))
            assertFalse(UpdateVerifier.verifyDigest(temp, "sha256:" + "f".repeat(64)))
        } finally {
            temp.delete()
        }
    }

    @Test
    fun widgetUpdateAllWidgets_completesWithoutCrash() {
        SonoraWidgetProvider.updateAllWidgets(context)
    }

    @Test
    fun widgetLayouts_inflateAllThreeArtworkGlassSizes() {
        val inflater = android.view.LayoutInflater.from(context)

        val root4x2 = inflater.inflate(R.layout.widget_sonora_4x2, null)
        assertNotNull(root4x2.findViewById(R.id.widget_backdrop_image))
        assertNotNull(root4x2.findViewById(R.id.widget_artwork))
        assertNotNull(root4x2.findViewById(R.id.widget_btn_favorite))
        assertNotNull(root4x2.findViewById(R.id.widget_btn_shuffle))
        assertNotNull(root4x2.findViewById(R.id.widget_btn_repeat))
        assertNotNull(root4x2.findViewById(R.id.widget_btn_play_pause_container))
        assertNotNull(root4x2.findViewById(R.id.widget_progress))
        assertEquals(
            context.getString(R.string.widget_default_title),
            root4x2.findViewById<android.widget.TextView>(R.id.widget_song_title).text.toString(),
        )

        val root4x1 = inflater.inflate(R.layout.widget_sonora_4x1, null)
        assertNotNull(root4x1.findViewById(R.id.widget_backdrop_image))
        assertNotNull(root4x1.findViewById(R.id.widget_artwork))
        assertNotNull(root4x1.findViewById(R.id.widget_btn_prev))
        assertNotNull(root4x1.findViewById(R.id.widget_btn_play_pause_container))
        assertNotNull(root4x1.findViewById(R.id.widget_btn_next))

        val root2x2 = inflater.inflate(R.layout.widget_sonora_2x2, null)
        assertNotNull(root2x2.findViewById(R.id.widget_backdrop_image))
        assertNotNull(root2x2.findViewById(R.id.widget_btn_play_pause_container))
        assertNotNull(root2x2.findViewById(R.id.widget_progress))
    }

    @Test
    fun sonoraRoute_encodesPercentSignsForSingleDecode() {
        val albumName = "Night Drive (100%)"
        val route = SonoraRoute.Album.createRoute(albumName)
        val encodedArg = route.removePrefix("album/")
        assertEquals(albumName, Uri.decode(encodedArg))
    }
}

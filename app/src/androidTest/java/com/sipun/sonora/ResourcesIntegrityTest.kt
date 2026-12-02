package com.sipun.sonora

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.view.LayoutInflater
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sipun.sonora.widget.SonoraWidgetProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ResourcesIntegrityTest {

    @Test
    fun formattedStringResources_renderExpectedValues() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEqualsContains(
            context.getString(R.string.delete_playlist_message, "Favorites"),
            "Favorites"
        )
        assertEqualsContains(context.getString(R.string.home_no_search_results, "Arijit"), "Arijit")
        assertEqualsContains(
            context.resources.getQuantityString(R.plurals.settings_crossfade_value, 4, 4),
            "4"
        )
        assertEqualsContains(context.getString(R.string.about_version_format, "3.1"), "3.1")
        assertFalse(context.getString(R.string.action_add_folder).contains("..."))
    }

    @Test
    fun widgetLayoutAndProviderInfo_inflateCleanly() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val view = LayoutInflater.from(context).inflate(R.layout.widget_sonora_4x2, null)
        assertNotNull(view.findViewById(R.id.widget_container))
        assertNotNull(view.findViewById(R.id.widget_song_title))
        assertNotNull(view.findViewById(R.id.widget_btn_play_pause))
        assertNotNull(view.findViewById(R.id.widget_progress))

        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, SonoraWidgetProvider::class.java)
        val providers = manager.installedProviders.filter { it.provider == provider }
        assertTrue(providers.isNotEmpty())
    }

    private fun assertEqualsContains(actual: String, expectedSubstring: String) {
        assertTrue(
            "Expected '$actual' to contain '$expectedSubstring'",
            actual.contains(expectedSubstring)
        )
    }
}

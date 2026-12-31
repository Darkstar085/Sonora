package com.sipun.sonora.ui.components

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MiniPlayerTideTest {
    @Test
    fun tideStops_stayOrderedAndFadeToTransparent() {
        val stops = miniPlayerTideStops(progress = 0.45f, accent = Color.Cyan, isDark = true)
        assertEquals(4, stops.size)
        assertEquals(0f, stops[0].first, 0.0001f)
        assertTrue(stops[1].first in 0f..stops[2].first)
        assertEquals(0.45f, stops[2].first, 0.0001f)
        assertTrue(stops[3].first in stops[2].first..1f)
        assertEquals(0f, stops[3].second.alpha, 0.0001f)
    }

    @Test
    fun tideStops_clampExtremesAndAdaptToLightTheme() {
        val low = miniPlayerTideStops(progress = -0.2f, accent = Color.Blue, isDark = false)
        assertEquals(0f, low[0].first, 0.0001f)
        assertEquals(0f, low[2].first, 0.0001f)
        assertEquals(0f, low[3].second.alpha, 0.0001f)

        val high = miniPlayerTideStops(progress = 1.4f, accent = Color.Blue, isDark = true)
        assertEquals(1f, high[2].first, 0.0001f)
        assertEquals(1f, high[3].first, 0.0001f)
        assertTrue(high[0].second.alpha > low[0].second.alpha)
    }
}

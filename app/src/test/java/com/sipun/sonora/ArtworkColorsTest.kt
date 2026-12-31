package com.sipun.sonora

import androidx.compose.ui.graphics.Color
import com.sipun.sonora.ui.theme.blendBackdropTint
import com.sipun.sonora.ui.theme.dominantColorFromPixels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkColorsTest {
    @Test
    fun dominantColorFromPixels_returnsNullForEmptyOrTransparent() {
        assertNull(dominantColorFromPixels(IntArray(0)))
        assertNull(dominantColorFromPixels(intArrayOf(0x00FF0000, 0x0000FF00)))
    }

    @Test
    fun dominantColorFromPixels_prefersVibrantBucketOverGray() {
        val gray = 0xFF808080.toInt()
        val purple = 0xFF9333EA.toInt()
        val pixels = IntArray(10) { if (it < 4) purple else gray }
        val result = dominantColorFromPixels(pixels)
        assertNotNull(result)
        val r = (result!! ushr 16) and 0xFF
        val g = (result ushr 8) and 0xFF
        val b = result and 0xFF
        assertTrue(b > g && r > g)
    }

    @Test
    fun dominantColorFromPixels_fallsBackToAverageWhenOnlyNeutral() {
        val darkGray = 0xFF404040.toInt()
        val result = dominantColorFromPixels(intArrayOf(darkGray, darkGray))
        assertEquals(darkGray, result)
    }

    @Test
    fun blendBackdropTint_shiftsBaseTowardDominantColor() {
        val base = Color.Black
        val dominant = Color(0xFF9333EA)
        val blended = blendBackdropTint(dominant, base, darkTheme = true)
        assertNotEquals(base, blended)
        assertTrue(blended.blue > blended.green)
    }
}

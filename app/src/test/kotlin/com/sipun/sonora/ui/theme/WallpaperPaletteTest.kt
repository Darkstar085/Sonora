package com.sipun.sonora.ui.theme

import androidx.compose.ui.graphics.Color
import com.sipun.sonora.data.preferences.DynamicPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperPaletteTest {
    private val seed = Color(0xFFE92B2B)

    @Test
    fun monochromePalette_producesNeutralGrays() {
        val palette = wallpaperPalette(seed, DynamicPalette.MONOCHROME, darkTheme = false)
        assertEquals(palette.primary.red, palette.primary.green, 0.001f)
        assertEquals(palette.primary.green, palette.primary.blue, 0.001f)
        assertEquals(palette.container.red, palette.container.blue, 0.001f)
    }

    @Test
    fun darkAndLightThemes_produceDistinctPrimaryContrast() {
        DynamicPalette.entries.forEach { style ->
            val light = wallpaperPalette(seed, style, darkTheme = false)
            val dark = wallpaperPalette(seed, style, darkTheme = true)
            assertTrue(
                "Expected dark primary to be brighter than light for $style",
                dark.primary.red + dark.primary.green + dark.primary.blue >
                    light.primary.red + light.primary.green + light.primary.blue,
            )
        }
    }

    @Test
    fun expressiveStyle_shiftsPrimaryFromTonalSpot() {
        val tonal = wallpaperPalette(seed, DynamicPalette.TONAL_SPOT, darkTheme = false)
        val expressive = wallpaperPalette(seed, DynamicPalette.EXPRESSIVE, darkTheme = false)
        assertNotEquals(tonal.primary, expressive.primary)
        assertNotEquals(tonal.secondary, tonal.tertiary)
    }
}

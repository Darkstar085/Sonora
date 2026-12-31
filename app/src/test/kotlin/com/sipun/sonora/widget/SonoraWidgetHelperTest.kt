package com.sipun.sonora.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class SonoraWidgetHelperTest {

    @Test
    fun formatWidgetSubtitle_handlesMissingFieldsCleanly() {
        assertEquals("Artist • Album", SonoraWidgetProvider.formatWidgetSubtitle("Artist", "Album"))
        assertEquals("Artist", SonoraWidgetProvider.formatWidgetSubtitle("Artist", ""))
        assertEquals("Album", SonoraWidgetProvider.formatWidgetSubtitle("  ", "Album"))
        assertEquals("", SonoraWidgetProvider.formatWidgetSubtitle("", ""))
    }

    @Test
    fun calculateWidgetProgress_clampsAndHandlesZeroDuration() {
        assertEquals(0, SonoraWidgetProvider.calculateWidgetProgress(5_000L, 0L))
        assertEquals(0, SonoraWidgetProvider.calculateWidgetProgress(-500L, 10_000L))
        assertEquals(50, SonoraWidgetProvider.calculateWidgetProgress(5_000L, 10_000L))
        assertEquals(100, SonoraWidgetProvider.calculateWidgetProgress(20_000L, 10_000L))
    }

    @Test
    fun resolveOnAccentColor_switchesForegroundForBrightAccents() {
        assertEquals(0xFFFFFFFF.toInt(), SonoraWidgetProvider.resolveOnAccentColor(0xFF2196F3.toInt()))
        assertEquals(0xFFFFFFFF.toInt(), SonoraWidgetProvider.resolveOnAccentColor(0xFFFF375F.toInt()))
        assertEquals(0xFF0F172A.toInt(), SonoraWidgetProvider.resolveOnAccentColor(0xFFFFEB3B.toInt()))
        assertEquals(0xFF0F172A.toInt(), SonoraWidgetProvider.resolveOnAccentColor(0xFFFFFFFF.toInt()))
    }

    @Test
    fun calculateTideWidthPx_scalesAndClamps() {
        assertEquals(0f, SonoraWidgetProvider.calculateTideWidthPx(-10, 440), 0.01f)
        assertEquals(220f, SonoraWidgetProvider.calculateTideWidthPx(50, 440), 0.01f)
        assertEquals(440f, SonoraWidgetProvider.calculateTideWidthPx(140, 440), 0.01f)
        assertEquals(0f, SonoraWidgetProvider.calculateTideWidthPx(50, -10), 0.01f)
    }
}

package com.sipun.sonora.ui.theme

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {

    @Test
    fun narrowCompactPhone_flagsNarrowAndCompactSinglePane() {
        val layout = classifyWindowLayout(widthDp = 320.dp, heightDp = 640.dp)

        assertEquals(SonoraWidthClass.COMPACT, layout.widthClass)
        assertEquals(SonoraHeightClass.NORMAL, layout.heightClass)
        assertTrue(layout.isNarrowCompact)
        assertFalse(layout.isLandscape)
        assertFalse(layout.useNavRail)
        assertFalse(layout.useTwoPane)
        assertFalse(layout.useExpandedTwoPane)
    }

    @Test
    fun standardPhonePortrait_isCompactSinglePane() {
        val layout = classifyWindowLayout(widthDp = 412.dp, heightDp = 915.dp)

        assertEquals(SonoraWidthClass.COMPACT, layout.widthClass)
        assertEquals(SonoraHeightClass.NORMAL, layout.heightClass)
        assertFalse(layout.isNarrowCompact)
        assertFalse(layout.useNavRail)
        assertFalse(layout.useTwoPane)
        assertEquals(150.dp, layout.cardGridMinColumnWidth)
    }

    @Test
    fun phoneLandscape_activatesTwoPaneAndShortHeight() {
        val layout = classifyWindowLayout(widthDp = 800.dp, heightDp = 380.dp)

        assertEquals(SonoraWidthClass.MEDIUM, layout.widthClass)
        assertEquals(SonoraHeightClass.SHORT, layout.heightClass)
        assertTrue(layout.isLandscape)
        assertTrue(layout.isShortHeight)
        assertTrue(layout.useNavRail)
        assertTrue(layout.useTwoPane)
        assertFalse(layout.useExpandedTwoPane)
    }

    @Test
    fun unfoldedFoldable_isMediumWithNavRailAndAdaptiveGrids() {
        val layout = classifyWindowLayout(widthDp = 673.dp, heightDp = 841.dp)

        assertEquals(SonoraWidthClass.MEDIUM, layout.widthClass)
        assertEquals(SonoraHeightClass.NORMAL, layout.heightClass)
        assertTrue(layout.useNavRail)
        assertFalse(layout.useTwoPane)
        assertFalse(layout.useExpandedTwoPane)
        assertEquals(300.dp, layout.listGridMinColumnWidth)
        assertEquals(164.dp, layout.cardGridMinColumnWidth)
    }

    @Test
    fun tabletOrDesktop_isExpandedTwoPane() {
        val layout = classifyWindowLayout(widthDp = 1280.dp, heightDp = 800.dp)

        assertEquals(SonoraWidthClass.EXPANDED, layout.widthClass)
        assertEquals(SonoraHeightClass.NORMAL, layout.heightClass)
        assertTrue(layout.isLandscape)
        assertTrue(layout.useNavRail)
        assertTrue(layout.useTwoPane)
        assertTrue(layout.useExpandedTwoPane)
        assertEquals(340.dp, layout.listGridMinColumnWidth)
        assertEquals(180.dp, layout.cardGridMinColumnWidth)
    }

    @Test
    fun resizableSplitScreenWindow_switchesBelowThreshold() {
        val wideEnoughTwoPane = classifyWindowLayout(widthDp = 700.dp, heightDp = 760.dp)
        assertTrue(wideEnoughTwoPane.useTwoPane)
        assertTrue(wideEnoughTwoPane.useNavRail)

        val splitHalf = classifyWindowLayout(widthDp = 420.dp, heightDp = 480.dp)
        assertFalse(splitHalf.useNavRail)
        assertFalse(splitHalf.useTwoPane)
        assertTrue(splitHalf.isShortHeight)
    }
}

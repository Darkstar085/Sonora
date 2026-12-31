package com.sipun.sonora.feature.nowplaying

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeroArtworkMorphTest {
    @Test
    fun expandFraction_holdsSquareDuringInitialPhaseThenEasesToFull() {
        assertEquals(0f, heroMorphExpandFraction(0f), 0.0001f)
        assertEquals(0f, heroMorphExpandFraction(HERO_HOLD_FRACTION), 0.0001f)
        val mid = heroMorphExpandFraction((HERO_HOLD_FRACTION + 1f) / 2f)
        assertTrue("Expected eased mid expand > 0.5, got $mid", mid > 0.5f && mid < 1f)
        assertEquals(1f, heroMorphExpandFraction(1f), 0.0001f)
    }

    @Test
    fun waveStrength_isZeroAtEndpointsAndPeaksMidBurst() {
        assertEquals(0f, heroMorphWaveStrength(0f), 0.0001f)
        assertEquals(0f, heroMorphWaveStrength(HERO_HOLD_FRACTION), 0.0001f)
        assertEquals(0f, heroMorphWaveStrength(1f), 0.0001f)
        val peak = heroMorphWaveStrength((HERO_HOLD_FRACTION + 1f) / 2f)
        assertTrue("Expected peak near 1.0, got $peak", peak > 0.95f)
    }

    @Test
    fun cornerDp_interpolatesFromStartToZero() {
        assertEquals(HERO_SQUARE_CORNER_DP, heroMorphCornerDp(0f), 0.0001f)
        assertEquals(HERO_SQUARE_CORNER_DP / 2f, heroMorphCornerDp(0.5f), 0.0001f)
        assertEquals(0f, heroMorphCornerDp(1f), 0.0001f)
    }

    @Test
    fun driftHelpers_stayWithinBoundsAndFreezeWhenTimeStops() {
        assertEquals(1f, heroDriftScale(0f), 0.0001f)
        val pausedTime = 4.2f
        val scale = heroDriftScale(pausedTime)
        assertTrue("Expected scale in [1.0, 1.04], got $scale", scale in 1f..1.04f)
        assertEquals(scale, heroDriftScale(pausedTime), 0.0001f)
        assertTrue(heroDriftShiftX(pausedTime) in -6f..6f)
        assertTrue(heroDriftShiftY(pausedTime) in -4f..4f)
    }

    @Test
    fun targetHeight_usesFallbackWhenUnmeasuredAndClampsExtremes() {
        assertEquals(
            882f * HERO_DEFAULT_HEIGHT_FRACTION,
            heroFrameTargetHeightDp(882f, null),
            0.01f,
        )
        assertEquals(558f, heroFrameTargetHeightDp(882f, 558f), 0.01f)
        assertEquals(882f * 0.35f, heroFrameTargetHeightDp(882f, 120f), 0.01f)
        assertEquals(882f * 0.80f, heroFrameTargetHeightDp(882f, 882f), 0.01f)
    }

    @Test
    fun shouldRunHeroMorph_skipsReplayWhenReturningToSameSong() {
        assertTrue(shouldRunHeroMorph(animatedAlbumArt = true, currentSongId = 10L, lastMorphedSongId = null))
        assertTrue(shouldRunHeroMorph(animatedAlbumArt = true, currentSongId = 11L, lastMorphedSongId = 10L))
        assertTrue(!shouldRunHeroMorph(animatedAlbumArt = true, currentSongId = 10L, lastMorphedSongId = 10L))
        assertTrue(!shouldRunHeroMorph(animatedAlbumArt = false, currentSongId = 11L, lastMorphedSongId = 10L))
    }
}

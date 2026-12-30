package com.beatofthedrum.alacdecoder

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class AlacDecodeUtilsTest {
    @Test
    fun createAlac_setsChannelAndSampleDimensions() {
        val alac = AlacDecodeUtils.create_alac(16, 2)
        assertEquals(16, alac.samplesize)
        assertEquals(2, alac.numchannels)
        assertEquals(4, alac.bytespersample)
    }

    @Test
    fun predictorDecompress_zeroCoefs_doesNotThrow() {
        val samples = intArrayOf(10, 20, 30, 40)
        val result = AlacDecodeUtils.predictor_decompress_fir_adapt(
            samples,
            samples.size,
            16,
            IntArray(32),
            0,
            0,
        )
        assertArrayEquals(intArrayOf(10, 20, 30, 40), result)
    }

    @Test
    fun predictorDecompress_diffOnlyMode_accumulatesDeltas() {
        val samples = intArrayOf(10, 5, -3, 8)
        val result = AlacDecodeUtils.predictor_decompress_fir_adapt(
            samples,
            samples.size,
            16,
            IntArray(32),
            0x1f,
            0,
        )
        assertArrayEquals(intArrayOf(10, 15, 12, 20), result)
    }

    @Test
    fun deinterlace16_basicAndWeightedOutputsStereoSamples() {
        val left = intArrayOf(100, -200)
        val right = intArrayOf(300, 50)
        val basicOut = IntArray(4)
        AlacDecodeUtils.deinterlace_16(left, right, basicOut, 2, 2, 0, 0)
        assertArrayEquals(intArrayOf(100, 300, -200, 50), basicOut)

        val weightedOut = IntArray(4)
        AlacDecodeUtils.deinterlace_16(intArrayOf(100), intArrayOf(40), weightedOut, 2, 1, 2, 1)
        assertArrayEquals(intArrayOf(130, 90, 0, 0), weightedOut)
    }

    @Test
    fun deinterlace24_packsLittleEndianTriplets() {
        val out = IntArray(6)
        AlacDecodeUtils.deinterlace_24(
            intArrayOf(0x030201),
            intArrayOf(0x060504),
            0,
            IntArray(1),
            IntArray(1),
            out,
            2,
            1,
            0,
            0,
        )
        assertArrayEquals(intArrayOf(0x01, 0x02, 0x03, 0x04, 0x05, 0x06), out)
    }
}

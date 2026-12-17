package com.asmrhelper.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicVisualizerMathTest {
    @Test fun signedBinsAndPackedEndpoints() {
        val fft = MusicVisualizerMath.decodeFft(byteArrayOf(100, -99, 3, -4, -3, 4, -1, 0))
        assertEquals(0f, fft[0], 0f)
        assertEquals(5f / 128, fft[1], 1e-6f)
        assertEquals(fft[1], fft[2], 1e-6f)
        assertEquals(1f / 128, fft[3], 1e-6f)
    }

    @Test fun unsignedSilenceIsQuiet() {
        val silent = ByteArray(512) { (-128).toByte() }
        assertEquals(0, MusicVisualizerMath.energy(silent))
        assertEquals(1, MusicVisualizerMath.energy(byteArrayOf(-127, 127)))
        assertTrue(MusicVisualizerMath.spectrum(FloatArray(128), silent).all { it == 0f })
    }

    @Test fun peaksStayInRangeOnShortCaptures() {
        val levels = MusicVisualizerMath.spectrum(floatArrayOf(0f, .2f, 1f), null)
        assertEquals(48, levels.size)
        assertTrue(levels.all { it in 0f..1f })
        assertTrue(levels.last() > levels.first())
        assertTrue(MusicVisualizerMath.spectrum(null, null).all { it == 0f })
    }

    @Test fun smoothingIndependentOfFrameRate() {
        val one = MusicVisualizerMath.smooth(0f, 1f, .032f)
        val half = MusicVisualizerMath.smooth(0f, 1f, .016f)
        assertEquals(one, MusicVisualizerMath.smooth(half, 1f, .016f), 1e-5f)
        assertTrue(one > 1f - MusicVisualizerMath.smooth(1f, 0f, .032f))
    }

    @Test
    fun nullWaveformReturnsZeros() {
        val bars = MusicVisualizerMath.barsFromWaveform(null, 4)
        assertEquals(4, bars.size)
        assertTrue(bars.all { it == 0f })
    }

    @Test
    fun bucketsAndAveragesWaveform() {
        val bars = MusicVisualizerMath.barsFromWaveform(byteArrayOf(-128, -128, 0, 0), 2)
        assertEquals(2, bars.size)
        assertEquals(0f, bars[0], 1e-6f)
        assertEquals(1f, bars[1], 1e-6f)
    }

    @Test
    fun zeroBarsReturnsEmpty() {
        assertEquals(0, MusicVisualizerMath.barsFromWaveform(byteArrayOf(1, 2, 3), 0).size)
    }

    @Test
    fun bucketsAndAveragesFft() {
        val bars = MusicVisualizerMath.barsFromFft(floatArrayOf(0f, 1f, 0f, 1f), 2)
        assertEquals(0.5f, bars[0], 1e-6f)
        assertEquals(0.5f, bars[1], 1e-6f)
    }
}

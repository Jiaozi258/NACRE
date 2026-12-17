package com.asmrhelper.player

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import com.asmrhelper.util.Duotone
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class SpectrumRepairTest {
    @Test fun twoIndependentColors() {
        val p = 0xff0a2030L
        val s = 0xff9040c0L
        assertEquals(p to s, Duotone.palette(p, s, false))
        assertEquals(0xfff5dfcfL to 0xff6fbf3fL, Duotone.palette(p, s, true))
    }

    @Test fun identifiesSineAndAmplitude() {
        val samples = FloatArray(1024) { (.5 * sin(2 * PI * 37 * it / 1024)).toFloat() }
        val levels = PcmSpectrum.analyze(samples)
        assertEquals(37, levels.indices.maxBy { levels[it] })
        assertEquals(.5f, levels[37], .001f)
    }

    @Test fun stereoPlaybackReachesDisplayBands() = runBlocking {
        val meter = AudioVisualizerController()
        val buffer = java.nio.ByteBuffer.allocate(1600 * 4).order(java.nio.ByteOrder.nativeOrder())
        repeat(1600) { i ->
            val sample = (8192 * sin(2 * PI * 17 * i / 1024)).toInt().toShort()
            buffer.putShort(sample).putShort(sample)
        }
        buffer.flip()
        meter.start()
        try {
            meter.offer(buffer, 2, 48000)
            val bins = withTimeout(3000) { meter.fftMagnitudes.first { it != null }!! }
            val wave = withTimeout(3000) { meter.waveformBytes.first { it != null }!! }
            val bands = com.asmrhelper.util.MusicVisualizerMath.spectrum(bins, wave)
            assertEquals(17, bins.indices.maxBy { bins[it] })
            assertTrue(bands.any { it > .5f })
            assertTrue(wave.any { it != (-128).toByte() })
        } finally {
            meter.release()
        }
    }

    @Test fun digitalSilence() {
        assertTrue(PcmSpectrum.analyze(FloatArray(1024)).all { it == 0f })
    }

    @Test fun readingDoesNotChangeStereoPlaybackBuffer() {
        val controller = AudioVisualizerController()
        val buffer = java.nio.ByteBuffer.allocate(8192).order(java.nio.ByteOrder.nativeOrder())
        repeat(4096) { buffer.putShort((it - 2048).toShort()) }
        buffer.flip()
        val bytes = buffer.array().copyOf()
        controller.start()
        controller.offer(buffer, 2, 44100)
        assertEquals(0, buffer.position())
        assertArrayEquals(bytes, buffer.array())
        controller.release()
        assertNull(controller.waveformBytes.value)
        assertNull(controller.fftMagnitudes.value)
    }
}

package com.asmrhelper.player

import com.asmrhelper.ui.play.lensScale
import com.asmrhelper.ui.play.lyricSeekMs
import com.asmrhelper.ui.theme.PlaybackOptions
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class Playback285Test {
    @Test fun pureTonesDriveDistinctRibbons() {
        for ((band, bin) in listOf(2, 20, 150).withIndex()) {
            val pcm = FloatArray(1024) { (.6 * sin(2 * PI * bin * it / 1024)).toFloat() }
            val frame = SpectralFrame(PcmSpectrum.analyze(pcm), 48000)
            assertTrue(frame.energy[band] > .5f)
            assertTrue(frame.energy.indices.filter { it != band }.all { frame.energy[it] < .001f })
            assertTrue(frame.columns.all { it in 0f..1f })
        }
    }

    @Test fun bandBoundaryFollowsStreamRate() {
        val bins = FloatArray(512).also { it[5] = 1f }
        assertEquals(1f,SpectralFrame(bins,32000).energy[0],0f)
        assertEquals(1f,SpectralFrame(bins,48000).energy[1],0f)
        for (rate in listOf(8000,44100,48000,96000,192000)) {
            assertEquals(1,SpectralFrame(bins,rate).columns.count { it > 0f })
        }
    }

    @Test fun noGhostPeaksOnSilenceOrAfterReset() {
        val history = SpectrumHistory()
        val silent = SpectralFrame(FloatArray(512),44100)
        repeat(64) { history.update(silent,1) }
        assertEquals(0f, history.envelope(0f),0f)
        assertTrue(history.impulse.all { it == 0f })
        val kick = SpectralFrame(FloatArray(512).also { it[2] = 1f },44100)
        history.update(kick,1)
        assertTrue(history.impulse[0] > 0f)
        assertTrue(history.at(0) > history.at(0,1f))
        repeat(120) { history.update(silent,1) }
        assertEquals(0f, history.envelope(2f),.001f)
        history.update(kick,1)
        history.clear()
        assertTrue(history.impulse.all { it == 0f })
        assertTrue((0..62).all { history.envelope(it.toFloat()) == 0f })
    }

    @Test fun lensFollowsViewportContinuouslyAndSymmetrically() {
        for (power in 0..2) {
            assertTrue(lensScale(0f,power)>1f)
            assertTrue(lensScale(.4f,power)>lensScale(.6f,power))
            assertEquals(lensScale(-1.5f,power),lensScale(1.5f,power),0f)
            assertTrue(lensScale(4f,power) in .6f.. .9f)
        }
        assertTrue(lensScale(0f,2)>lensScale(0f,0))
    }

    @Test fun lyricSeekCompensatesOffsetAndClampsStart() {
        assertEquals(9000L,lyricSeekMs(10000,1000))
        assertEquals(11000L,lyricSeekMs(10000,-1000))
        assertEquals(0L,lyricSeekMs(500,1250))
    }

    @Test fun defaultStyleUsesWovenRibbonsAndEqualReflection() {
        val defaults=PlaybackOptions.defaults
        assertEquals(1, defaults["weave"])
        assertEquals(1, defaults["mirror"])
        PlaybackOptions.ranges.forEach { (key, range) -> assertTrue((defaults[key] ?: 0) in range) }
    }
}

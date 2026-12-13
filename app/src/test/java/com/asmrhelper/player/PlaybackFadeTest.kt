package com.asmrhelper.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackFadeTest {
    @Test fun durationIsClampedAndSnapsToTenths() {
        assertEquals(300, PlaybackFade.ambientMs(20))
        assertEquals(600, PlaybackFade.ambientMs(599))
        assertEquals(1000, PlaybackFade.ambientMs(1200))
    }

    @Test fun pauseRampsFromActualGainToSilence() {
        val levels = (0L..500L).map { PlaybackFade.interpolate(.6f, 0f, it, 500) }
        assertEquals(.6f, levels.first(), .0001f)
        assertEquals(0f, levels.last(), .0001f)
        assertTrue(levels.zipWithNext().all { (a, b) -> a >= b })
        assertEquals(0f, PlaybackFade.interpolate(.4f, 0f, 0, 0), .0001f)
    }

    @Test fun loopingAndOneShotUseBothEdgesAtEachSetting() {
        for (ms in 300..1000 step 100) {
            fun gain(position: Long) = PlaybackFade.ambientGain(position, 10000, position, ms)
            assertEquals(0f, gain(0), .0001f)
            assertEquals(.5f, gain(ms / 2L), .0001f)
            assertEquals(1f, gain(5000), .0001f)
            assertEquals(.5f, gain(10000 - ms / 2L), .0001f)
            assertEquals(0f, gain(10000), .0001f)
        }
    }

    @Test fun shortClipAndUnknownDurationAreHandled() {
        assertEquals(1f, PlaybackFade.ambientGain(100, 200, 100, 1000), .0001f)
        assertEquals(.5f, PlaybackFade.ambientGain(150, 200, 150, 1000), .0001f)
        assertEquals(1f, PlaybackFade.ambientGain(3000, -1, 2000, 800), .0001f)
    }

    @Test fun resumeInMiddleStartsAtZeroAndNeverJumpsAboveTail() {
        assertEquals(0f, PlaybackFade.ambientGain(2000, 5000, 0, 800), .0001f)
        assertEquals(.5f, PlaybackFade.ambientGain(2400, 5000, 400, 800), .0001f)
        assertEquals(.25f, PlaybackFade.ambientGain(4800, 5000, 400, 800), .0001f)
    }
}

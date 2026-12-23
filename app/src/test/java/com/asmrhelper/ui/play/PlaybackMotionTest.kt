package com.asmrhelper.ui.play

import com.asmrhelper.ui.studio.layoutOrder
import org.junit.Assert.*
import org.junit.Test

class PlaybackMotionTest {
    @Test fun narrowToolsKeepBothIconAndText() {
        assertFalse(stackToolLabel(68, 16, 48, 4))
        assertTrue(stackToolLabel(67, 16, 48, 4))
        assertTrue(stackToolLabel(76, 16, 88, 4))
    }

    @Test fun savedLayoutKeepsToolIdentityAndVisibility() {
        val saved = layoutOrder("!8,10,2,1,10,99", false)
        assertEquals(listOf(8 to false, 10 to true, 2 to true, 1 to true), saved.take(4))
        assertEquals((0..10).toList(), saved.map { it.first }.sorted())
    }

    @Test fun phaseMatchesBreathAtEveryBoundary() {
        assertEquals(BreathPhase.INHALE, BreathPhase.at(0))
        assertEquals(BreathPhase.INHALE, BreathPhase.at(3999))
        assertEquals(BreathPhase.FULL, BreathPhase.at(4000))
        assertEquals(BreathPhase.EXHALE, BreathPhase.at(8000))
        assertEquals(BreathPhase.EMPTY, BreathPhase.at(12000))
        assertEquals(BreathPhase.INHALE, BreathPhase.at(16000))
        assertTrue(BreathPhase.FULL.expanded)
        assertFalse(BreathPhase.EMPTY.expanded)
    }

    @Test fun longSleepDoesNotAccumulateBreathingDrift() {
        assertEquals(BreathPhase.EXHALE, BreathPhase.at(16000L * 500_000 + 8050))
    }

    @Test fun seekPreviewStaysWithinBounds() {
        assertEquals(0L, seekTimestamp(-.01f, 100))
        assertEquals(0L, seekTimestamp(Float.NaN, 100))
        assertEquals(0L, seekTimestamp(.5f, -1))
        assertEquals(500L, seekTimestamp(.5f, 1000))
        assertEquals(1000L, seekTimestamp(1.2f, 1000))
    }

    @Test fun longRecordingEndIsExact() {
        assertEquals(86_400_003L, seekTimestamp(1f, 86_400_003L))
    }
}

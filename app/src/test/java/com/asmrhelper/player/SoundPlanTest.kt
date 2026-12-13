package com.asmrhelper.player

import org.junit.Assert.*
import org.junit.Test

class SoundPlanTest {
    @Test fun roundTripKeepsPerLayerSettingsAndCues() {
        val plan = SoundPlan(
            listOf(Layer("builtin:ambient_rain", 42, -100, false, 0, true), Layer("溪流.mp3")),
            listOf(SoundCue(0, CueAction.MAIN, 55, 1), SoundCue(15, CueAction.AMBIENT_ONLY),
                SoundCue(30, CueAction.STOP, seconds = 60))
        )
        assertEquals(plan, SoundPlan.decode(plan.encode()))
        assertEquals(SoundPlan(), SoundPlan.decode(SoundPlan().encode()))
    }

    @Test fun rejectsOverlappingLayersAndUnsafeValuesOnImport() {
        val layer = Layer("a")
        listOf(listOf(layer, layer), List(4) { Layer(it.toString()) }, listOf(layer.copy(gain = 101)),
            listOf(layer.copy(pan = -101)), listOf(layer.copy(fade = -1)), listOf(Layer(""))).forEach {
            assertThrows(IllegalArgumentException::class.java) { SoundPlan.decode(SoundPlan(it).encode()) }
        }
    }

    @Test fun rejectsInvalidTimelineOrder() {
        val cue = SoundCue(5, CueAction.MAIN)
        val stop = SoundCue(6, CueAction.STOP)
        listOf(listOf(cue, cue), listOf(stop, cue.copy(minute = 7)), listOf(cue, cue.copy(minute = 2)),
            listOf(stop.copy(seconds = 61)), listOf(cue.copy(minute = -1))).forEach {
            assertThrows(IllegalArgumentException::class.java) { SoundPlan(cues = it).checked() }
        }
    }

    @Test fun panningAndFadesRespectLimits() {
        val track = Layer("a", 50)
        assertEquals(0.25f to 0.25f, mixLevels(track, 0.5f))
        assertEquals(0.5f to 0f, mixLevels(track, 1f, -100))
        assertEquals(0f to 0.5f, mixLevels(track, 1f, 100))
        assertEquals(0f to 0f, mixLevels(track, 0f))
        assertEquals(1f to 1f, mixLevels(track, 3f))
    }

    @Test fun pausedOrReversedClockDoesNotAdvancePlan() {
        assertEquals(0L, elapsedPlanMs(10, 60010, false))
        assertEquals(0L, elapsedPlanMs(15, 10, true))
        assertEquals(100L, elapsedPlanMs(60010, 60110, true))
    }
}

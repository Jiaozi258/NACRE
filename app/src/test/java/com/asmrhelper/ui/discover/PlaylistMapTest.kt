package com.asmrhelper.ui.discover

import org.junit.Assert.*
import org.junit.Test

class PlaylistMapTest {
    @Test fun stableWithoutOverlaps() {
        for (n in 1..100) {
            val ids = (1..n).map { it.toString() }
            val spots = initialSpots(ids)
            assertEquals(spots, initialSpots(ids))
            assertEquals(n, spots.size)
            spots.forEach { (id, pos) ->
                assertFalse(spots.any { it.key != id && it.value.overlaps(pos) })
            }
        }
    }

    private val start = mapOf("a" to Spot(0f, 0f), "b" to Spot(200f, 0f), "c" to Spot(400f, 0f))

    @Test fun freeMove() {
        val target = Spot(99f, 245f)
        assertEquals(start + ("a" to target), placeCard(start, "a", target))
    }

    @Test fun dropOnOneSwaps() {
        val moved = placeCard(start, "a", Spot(190f, 0f))
        assertEquals(start["a"], moved["b"])
        assertEquals(start["b"], moved["a"])
        assertEquals(start["c"], moved["c"])
    }

    @Test fun dropOnTwoCancels() {
        assertEquals(start, placeCard(start, "a", Spot(300f, 0f)))
    }
}

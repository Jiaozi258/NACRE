package com.asmrhelper.ui.discover

import org.junit.Assert.*
import org.junit.Test

class ScrollThresholdTest {
    private val trigger = ScrollThreshold(32f)

    @Test fun collapsesAfterAccumulatedScroll() {
        assertNull(trigger.move(-20f))
        assertEquals(true, trigger.move(-12f))
        assertNull(trigger.move(-1f))
    }

    @Test fun expandsOnReverseScroll() {
        assertEquals(true, trigger.move(-80f))
        assertNull(trigger.move(16f))
        assertEquals(false, trigger.move(16f))
    }

    @Test fun jitterDoesNotTrigger() {
        repeat(10) {
            assertNull(trigger.move(27f))
            assertNull(trigger.move(-22f))
        }
        assertEquals(true, trigger.move(-10f))
    }
}

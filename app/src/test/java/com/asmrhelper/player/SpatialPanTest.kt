package com.asmrhelper.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class SpatialPanTest {
    @Test fun panMovesInBothDirectionsAroundManualBalance() {
        assertTrue(panBalance(0f, -0.85f) < 0f)
        assertTrue(panBalance(0f, 0.85f) > 0f)
        assertEquals(0.3f, panBalance(0.3f, 0f), 0.0001f)
        assertEquals(-1f, panBalance(-1f, 1f), 0.0001f)
        assertEquals(1f, panBalance(1f, -1f), 0.0001f)
    }

    @Test fun stereoPcmRampsToRightThenReturnsToCenter() {
        val processor = StereoBalanceAudioProcessor()
        fun frameAtEnd(target: Float): Pair<Int, Int> {
            processor.setBalance(target)
            val input = ByteBuffer.allocateDirect(16).order(ByteOrder.nativeOrder())
            repeat(8) { input.putShort(1000) }
            input.flip()
            processor.queueInput(input)
            val out = processor.output
            return out.getShort(12).toInt() to out.getShort(14).toInt()
        }
        assertEquals(0 to 1000, frameAtEnd(1f))
        assertEquals(1000 to 1000, frameAtEnd(0f))
        assertEquals(1000 to 0, frameAtEnd(-1f))
    }
}

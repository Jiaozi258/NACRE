package com.asmrhelper.ui.play

import androidx.compose.ui.graphics.Color
import com.asmrhelper.ui.play.folia.coverTones
import com.asmrhelper.player.SessionTiming
import org.junit.Assert.*
import org.junit.Test

class BackdropAndSessionTest {
    @Test fun grayStaysGrayAndSingleHueKeepsItsChannels() {
        for (c in listOf(Color.Black,Color.Gray,Color.White)) {
            val (a,b)=flowColors(c,c)
            assertNotEquals(a,b)
            for (tone in listOf(a,b)) {
                assertEquals(tone.red,tone.green,0.001f)
                assertEquals(tone.red,tone.blue,0.001f)
            }
        }
        val (a,b)=flowColors(Color.Red,Color.Red)
        assertTrue(a.red>a.blue && b.red>b.blue && b.blue==b.green)
    }
    @Test fun dominantAndSecondaryIgnoreTinyLogos() {
        assertEquals(0xFF207050L to 0xFFF1E0BFL,
            coverTones(listOf(0xFF0000 to 4,0x207050 to 93,0xF1E0BF to 40)))
        assertEquals(0xFF222222L to 0xFF222222L,coverTones(listOf(0x222222 to 600,0xFF0000 to 1)))
        assertNull(coverTones(emptyList()))
    }
    @Test fun progressDoesNotRepublishAtEveryTick() {
        val sync=SessionTiming()
        val updates=(0L..60000L step 200).count { sync.update(it,it,1f,false) }
        assertEquals(7,updates)
        assertTrue(sync.update(60200,15000,1f,false))
        assertTrue(sync.update(60400,15200,0f,false))
        assertFalse(sync.update(90500,15200,0f,false))
        assertTrue(sync.update(90600,15300,0f,false))
        assertTrue(sync.update(90700,15300,0f,true))
    }
    @Test fun speedChangesKeepProgressAligned() {
        val sync=SessionTiming()
        assertTrue(sync.update(0,0,1f,false))
        assertTrue(sync.update(500,500,2f,false))
        assertFalse(sync.update(3000,5500,2f,false))
    }
}

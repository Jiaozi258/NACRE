package com.asmrhelper.player

import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class BiliRangeTest {
    @Test fun continuousAndLastPartial() {
        val r = BiliRange(0)
        assertEquals("bytes=0-4194303", r.header)
        r.accept("bytes 0-4194303/4194306")
        assertEquals(4194306L,r.length)
        repeat(64) { r.advance(65536) }
        assertFalse(r.done)
        assertEquals("bytes=4194304-4194305",r.header)
        r.accept("bytes 4194304-4194305/4194306")
        r.advance(2)
        assertTrue(r.done)
    }

    @Test fun seekAndShortServerChunks() {
        val r = BiliRange(77,10)
        assertEquals("bytes=77-86",r.header)
        r.accept("bytes 77-79/100")
        r.advance(3)
        assertEquals("bytes=80-86",r.header)
        r.accept("bytes 80-86/100")
        r.advance(7)
        assertTrue(r.done)
    }

    @Test fun rejectsGapsAndTruncation() {
        val r=BiliRange(0)
        for (v in listOf(null,"bytes 0-4/*","bytes 2-3/10","bytes 0-4/4"))
            assertThrows(IOException::class.java) { r.accept(v) }
        r.accept("bytes 0-1/10")
        assertThrows(IOException::class.java) { r.advance(-1) }
        r.advance(2)
        assertThrows(IOException::class.java) { r.accept("bytes 2-4/11") }
        assertThrows(IOException::class.java) { r.acceptFull(10) }
    }

    @Test fun fullResponseAndHosts() {
        val r = BiliRange(0,3)
        r.acceptFull(10)
        r.advance(3)
        assertTrue(r.done)
        assertTrue(isBiliMedia("xy.mcdn.bilivideo.cn"))
        assertTrue(isBiliMedia("xy.bilivideo.com"))
        assertFalse(isBiliMedia("xy.bilivideo.com.example.org"))
        assertFalse(isBiliMedia("music.126.net"))
    }
}

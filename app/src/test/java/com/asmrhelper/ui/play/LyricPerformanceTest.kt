package com.asmrhelper.ui.play

import com.asmrhelper.util.WordLyric
import com.asmrhelper.util.WordLyricLine
import org.junit.Assert.*
import org.junit.Test

class LyricPerformanceTest {
    @Test fun stylesAreStableAndOldPreferencesAreSafe() {
        assertEquals(10, Performance.entries.size)
        Performance.entries.forEach { assertSame(it,Performance.restore(it.name)) }
        assertSame(Performance.ORIGINAL,Performance.restore(null))
        assertSame(Performance.ORIGINAL,Performance.restore("missing"))
    }

    @Test fun clockFreezesWhenPausedAndSnapsOnSeek() {
        val clock = StageClock()
        clock.sample(4000,1000,true,1.5f)
        assertEquals(4150L,clock.positionAt(1100))
        clock.sample(4250,1200,false,1.5f)
        assertEquals(4250L,clock.positionAt(3300))
        clock.sample(50,3400,true,.75f)
        assertEquals(125L,clock.positionAt(3500))
        clock.sample(9020,3600,true,.75f)
        assertEquals(9020L,clock.positionAt(3600))
        assertTrue(clock.positionAt(50000) < 9300)
    }

    @Test fun lineLookupSurvivesSeeksAndSimultaneousLines() {
        val lines = listOf(100L,800L,800L,3000L).map { WordLyricLine(it,it+500,"x") }
        assertEquals(0,stageLine(lines,0))
        assertEquals(2,stageLine(lines,800))
        assertEquals(3,stageLine(lines,10000))
        assertEquals(0,stageLine(lines,799))
    }

    @Test fun wordsHoldThroughSilence() {
        val line = WordLyricLine(100,1200,"星 光",listOf(
            WordLyric(100,300,"星"),WordLyric(800,1200,"光")))
        assertEquals(0f,sungOffset(line,99),.01f)
        assertEquals(.5f,sungOffset(line,200),.01f)
        assertEquals(1f,sungOffset(line,700),.01f)
        assertEquals(2.5f,sungOffset(line,1000),.01f)
        assertEquals(3f,sungOffset(line,1300),.01f)
    }

    @Test fun lineOnlyAndBrokenTimingStayBounded() {
        val line = WordLyricLine(100,500,"abcd")
        assertEquals(2f,sungOffset(line,300),.01f)
        assertEquals(4f,sungOffset(line,800),.01f)
        assertEquals(0f,sungOffset(line,0),.01f)
        val invalid = line.copy(endMs=100,words=listOf(WordLyric(0,0,"?")))
        assertTrue(sungOffset(invalid,140).isFinite())
    }
}

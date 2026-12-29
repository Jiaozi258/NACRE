package com.asmrhelper.ui.play

import com.asmrhelper.util.WordLyric
import com.asmrhelper.util.WordLyricLine
import org.junit.Assert.*
import org.junit.Test

class LyricPerformanceTest {
    @Test fun stylesAreStableAndOldPreferencesAreSafe() {
        assertEquals(9, Performance.entries.size)
        for (removed in listOf("WHISPER","STILL","VERSE","ORBIT")) {
            assertSame(Performance.ORIGINAL,Performance.restore(removed))
        }
        Performance.entries.forEach { assertSame(it,Performance.restore(it.name)) }
        assertSame(Performance.ORIGINAL,Performance.restore(null))
        assertSame(Performance.ORIGINAL,Performance.restore("missing"))
    }

    @Test fun multilingualUnitsRespectWordsAndHan() {
        val l=WordLyricLine(50,4050,"风起 don't stop かな 우리")
        val units=sungUnits(l,l.endMs)
        assertEquals(listOf("风","起","don't","stop","か","な","우","리"),
            units.map { l.text.substring(it.from,it.to) })
        assertEquals(50L,units.first().start)
        assertEquals(4050L,units.last().end)
        assertTrue(units.zipWithNext().all { (a,b)->a.end==b.start })
    }

    @Test fun timingSplitsCjkButKeepsEnglishSyllablesTogether() {
        val line=WordLyricLine(0,3500,"风起 again",listOf(WordLyric(0,1200,"风起"),
            WordLyric(1500,2000,"a"),WordLyric(2000,3150,"gain")))
        val u=sungUnits(line,3500)
        assertEquals(3,u.size)
        assertEquals(600L,u[1].start)
        assertEquals(1500L,u.last().start)
        assertEquals(3150L,u.last().end)
        assertTrue(sungUnits(WordLyricLine(0,100,"   "),100).isEmpty())
    }

    @Test fun handTurnsOncePerLineAndHoldsDuringGaps() {
        val lines=listOf(WordLyricLine(400,1600,"a"),WordLyricLine(2000,3300,"b"),
            WordLyricLine(8400,9600,"c"))
        assertEquals(2000L,lineEnd(lines,0))
        assertEquals(.5f,linePhase(1200,400,lineEnd(lines,0)),.001f)
        assertEquals(0f,linePhase(2000,2000,lineEnd(lines,1)),.001f)
        assertEquals(1f,linePhase(4700,2000,lineEnd(lines,1)),.001f)
        assertEquals(9600L,lineEnd(lines,2))
    }

    @Test fun forecastUsesPrecipitationAndNight() {
        assertEquals("night",skyFor(3,false,false))
        assertEquals("snow",skyFor(73,true,false))
        assertEquals("rain",skyFor(61,true,true))
        assertEquals("overcast",skyFor(3,false,true))
        assertEquals("sun",skyFor(0,false,true))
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
        assertEquals(0f,WordSweep(line).at(99),.01f)
        assertEquals(.5f,WordSweep(line).at(200),.01f)
        assertEquals(1f,WordSweep(line).at(700),.01f)
        assertEquals(2.5f,WordSweep(line).at(1000),.01f)
        assertEquals(3f,WordSweep(line).at(1300),.01f)
    }

    @Test fun missingOrBrokenTimingSkipsWordSweep() {
        val line = WordLyricLine(100,500,"abcd")
        assertFalse(WordSweep(line).valid)
        assertEquals(-1f, WordSweep(line).at(300), .01f)
        assertFalse(WordSweep(line.copy(words=listOf(WordLyric(0,100,"?")))).valid)
        assertFalse(WordSweep(line.copy(words=listOf(WordLyric(5,5,"a")))).valid)
    }

    @Test fun noPrematureLyricsAndNoFabricatedGaps() {
        val lines = listOf(WordLyricLine(1500,2500,"one"), WordLyricLine(8000,14000,"two"),
            WordLyricLine(14000,15000,"three"))
        assertEquals(1500L, gapUntil(lines,0,1000))
        assertNull(gapUntil(lines,0,1500))
        assertNull(gapUntil(lines,0,2700))
        assertEquals(8000L, gapUntil(lines,0,3000))
        assertNull(gapUntil(lines,1,13000))
        assertNull(gapUntil(lines,2,22000))
    }

    @Test fun timedPhrasesCanRepeat() {
        val line = WordLyricLine(0,500,"ha ha", listOf(WordLyric(0,100,"ha"),WordLyric(300,500,"ha")))
        val sweep = WordSweep(line)
        assertEquals(2f,sweep.at(200),.001f)
        assertEquals(4f,sweep.at(400),.001f)
    }

    @Test fun smallCorrectionsStayContinuous() {
        val clock = StageClock()
        clock.sample(1000,0,true,1f)
        clock.sample(1160,200,true,1f)
        assertEquals(1200L,clock.positionAt(200))
        assertTrue(clock.positionAt(240) in 1201L..1239L)
        clock.sample(500,300,true,.5f)
        assertEquals(550L,clock.positionAt(400))
    }

    @Test fun islandRespondsToSlowDragsAndFlicks() {
        assertTrue(expandIsland(.7f,0f))
        assertFalse(expandIsland(.3f,0f))
        assertTrue(expandIsland(.13f,5f))
        assertFalse(expandIsland(.88f,-5f))
    }

    @Test fun captionsStayWithTheirOwnLine() {
        val lines = listOf(WordLyricLine(100,900,"A"),WordLyricLine(900,1800,"B"))
        val translation = listOf(WordLyricLine(110,900,"x"),WordLyricLine(100,900,"y"))
        val romanization = listOf(WordLyricLine(110,120,"z"),WordLyricLine(9900,9999,"late"))
        val both = com.asmrhelper.util.alignCaptions(lines,com.asmrhelper.util.LyricCaptionMode.BOTH,
            translation,romanization)
        assertEquals("y\nz", both[0].text)
        assertEquals("", both[1].text)
        assertTrue(com.asmrhelper.util.alignCaptions(lines,com.asmrhelper.util.LyricCaptionMode.OFF,
            translation,romanization).isEmpty())
    }
}

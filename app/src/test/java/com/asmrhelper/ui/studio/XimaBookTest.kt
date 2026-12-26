package com.asmrhelper.ui.studio

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONArray

class XimaBookTest {
    private val album = XimaId("album","123")
    private val sound = XimaId("sound","456")
    private val sample = XimaBook(album, "Book").record(sound, "Chapter", 78, 121, false)

    @Test fun sharedText() {
        val url = XimaId.link("《名字》 https://www.ximalaya.com/album/123?share=ab。")!!
        assertEquals(album, XimaId.parse(url.toString()))
        assertEquals("https://m.ximalaya.com/album/123", XimaId.parse(url.toString())?.url)
    }
    @Test fun episodeVariants() {
        assertEquals(sound, XimaId.parse("https://m.ximalaya.com/share/sound/456"))
        assertEquals(sound, XimaId.parse("https://www.ximalaya.com/youshengshu/123/456"))
        assertEquals(sound, XimaId.parse("https://www.ximalaya.com/track/456"))
        assertEquals("xima.tv", XimaId.link("收听 https://xima.tv/1_abc")?.host)
    }
    @Test fun rejectUnrelatedLinks() {
        assertNull(XimaId.link("https://m.ximalaya.com.invalid/sound/1"))
        assertNull(XimaId.link("https://evil@xima.tv/a"))
        assertNull(XimaId.link("https://b23.tv/share"))
        assertNull(XimaId.parse("https://www.ximalaya.com/album/abc"))
        assertNull(XimaId.fromKey("sound/456?q=1"))
    }
    @Test fun restartKeepsChapter() {
        assertEquals(listOf(sample), XimaBook.decode(JSONArray().put(sample.json()).toString()))
    }
    @Test fun corruptRowDoesNotDiscardShelf() {
        assertEquals(listOf(sample), XimaBook.decode(JSONArray().put("bad").put(sample.json()).toString()))
        assertTrue(XimaBook.decode("{").isEmpty())
    }
    @Test fun reorderingKeepsOneCopy() {
        val updated = sample.record(sound, "", 90, 140, true)
        assertEquals(listOf(updated), listOf(sample).putBook(updated))
        assertEquals("Chapter", updated.chapterName)
        assertTrue(updated.manual)
    }
    @Test fun singleEpisodeCannotBeReplaced() {
        val item = XimaBook(sound,"Single")
        assertEquals(item,item.record(XimaId("sound","9"), "", 4, 100, false))
    }
    @Test fun positionLimits() {
        assertEquals(121, sample.record(sound,"",999,121,false).seconds)
        assertEquals(0, sample.record(sound,"",-2,0,false).seconds)
    }
    @Test fun chapterHistorySurvivesSwitchAndRestart() {
        val second = XimaId("sound","457")
        val next = sample.record(second,"Next",32,100,false)
        val restored = XimaBook.decode(JSONArray().put(next.json()).toString()).single()
        assertEquals(78,restored.savedPosition(sound))
        assertEquals(32,restored.savedPosition(second))
        val back = restored.record(sound, "Chapter", 0, 121, true)
        assertEquals(0,back.savedPosition(sound))
        assertEquals(32,back.savedPosition(second))
    }
    @Test fun findChapterOrId() {
        val shelf = listOf(sample)
        assertEquals(shelf, shelf.visibleBooks("chapter",emptySet()))
        assertEquals(shelf, shelf.visibleBooks("123",emptySet()))
        assertTrue(shelf.visibleBooks("other",emptySet()).isEmpty())
    }
    @Test fun pinnedFirstDoesNotChangeOriginalOrder() {
        val other = XimaBook(sound,"B")
        val books = listOf(sample,other)
        assertEquals(listOf(other,sample),books.visibleBooks("",setOf(sound.key)))
        assertEquals(sample,books.first())
    }
    @Test fun skipDoesNotCrossBounds() {
        assertEquals(0L,bookSeek(6000,-15000,100000))
        assertEquals(100000L,bookSeek(91000,15000,100000))
        assertEquals(75000L,bookSeek(60000,15000,100000))
        assertEquals(0L,bookSeek(0,15000,0))
    }
    @Test fun completedEpisodesRestart() {
        assertEquals(0,resumePoint(170,170))
        assertEquals(160,resumePoint(160,170))
        assertEquals(160,resumePoint(160,0))
    }
    @Test fun timeFormats() {
        assertEquals(3723,parseXimaTime("1：02：03"))
        assertEquals(3723,parseXimaTime(ximaTime(3723)))
        assertNull(parseXimaTime("00:60"))
        assertNull(parseXimaTime("-2:01"))
        assertNull(parseXimaTime("1:60:00"))
    }
}

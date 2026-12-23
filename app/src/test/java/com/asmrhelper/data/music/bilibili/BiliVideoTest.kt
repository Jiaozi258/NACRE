package com.asmrhelper.data.music.bilibili

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class BiliVideoTest {
    private val id = "BV1xx411c7mD"

    @Test fun parseSharedMessageAndPreservePage() {
        val link = BiliLink.parse("【演奏会】 https://www.bilibili.com/video/$id/?p=2&share=1。")
        assertEquals(BiliLink(id, 2), link)
        assertEquals("https://www.bilibili.com/video/$id?p=2", link?.url)
        assertEquals(BiliLink(id), BiliLink.parse(id))
        assertEquals("b23.tv", BiliLink.shareUrl("分享 https://b23.tv/test123")?.host)
    }

    @Test fun rejectOtherHostsAndBadPages() {
        assertNull(BiliLink.parse("https://www.bilibili.com.invalid/video/$id"))
        assertNull(BiliLink.parse("https://www.bilibili.com/video/$id?p=0"))
        assertNull(BiliLink.shareUrl("https://b23.tv@invalid.org/video/$id"))
        assertNull(BiliLink.parse("BV123"))
    }

    @Test fun correctCidAndDurationEvenWithRootCid() {
        val view = JSONObject("""{"data":{"title":"A","duration":30,"cid":1,"pages":[
            {"page":1,"cid":1,"duration":10},{"page":2,"cid":5000000000,"duration":20,"part":"B"}]}}""")
        val video = BiliLink(id, 2).video(view)!!
        assertEquals(5000000000L, video.selected.cid)
        assertEquals(20L, video.selected.seconds)
        assertEquals("A · P2 B", video.displayTitle)
        assertNull(BiliLink(id, 3).video(view))
    }

    @Test fun singlePartUsesRootWhenPagesAbsent() {
        val view = JSONObject("""{"data":{"cid":77,"duration":19}}""")
        assertEquals(77L, BiliLink(id).video(view)?.selected?.cid)
        assertNull(BiliLink(id, 2).video(view))
        assertNull(BiliLink(id).video(JSONObject()))
    }

    @Test fun skipMissingTracksAndDeduplicateBackups() {
        val response = JSONObject("""{"data":{"dash":{"audio":[{},{"base_url":"//a.test/1",
            "backup_url":["http://a.test/1","https://b.test/2"]},{"baseUrl":"https://c.test/3",
            "backupUrl":["","file:///bad"]}]}}}""")
        assertEquals(listOf("https://a.test/1","https://b.test/2","https://c.test/3"),
            BilibiliJson.streamUrls(response, true))
    }

    @Test fun preferCompatibleAac() {
        val response = JSONObject("""{"data":{"dash":{"audio":[{"baseUrl":"https://x.test/1"},
            {"baseUrl":"https://x.test/2","codecs":"mp4a.40.2"}]}}}""")
        assertEquals("https://x.test/2", BilibiliJson.parsePlayUrl(response))
    }

    @Test fun neverSaveMuxedVideoAsAudioOrPlayOnlyFirstSegment() {
        val response = JSONObject("""{"data":{"durl":[{"url":"https://a.test/1"}]}}""")
        assertEquals("https://a.test/1", BilibiliJson.parsePlayUrl(response))
        assertTrue(BilibiliJson.streamUrls(response, true).isEmpty())
        val split = JSONObject("""{"data":{"durl":[{"url":"https://a.test/1"},{"url":"https://a.test/2"}]}}""")
        assertTrue(BilibiliJson.streamUrls(split).isEmpty())
    }
    @Test fun backupThenRefreshSkipsEveryFailedAddress() = kotlinx.coroutines.runBlocking {
        val backup = BiliRoutes(listOf("a", "b")).afterFailure("a") { error("premature refresh") }
        assertEquals("b", backup.next)
        val fresh = backup.afterFailure("b") { listOf("a", "b", "c") }
        assertEquals("c", fresh.next)
        assertNull(fresh.afterFailure("c") { error("double refresh") }.next)
    }

    @Test fun singleExpiredUrlRefreshesOnlyOnce() = kotlinx.coroutines.runBlocking {
        val fresh = BiliRoutes(listOf("old")).afterFailure("old") { listOf("new") }
        assertEquals("new", fresh.next)
        assertNull(fresh.afterFailure("new") { error("double refresh") }.next)
        assertNull(BiliRoutes(listOf("old")).afterFailure("old") { listOf("old") }.next)
    }
}

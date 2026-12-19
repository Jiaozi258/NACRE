package com.asmrhelper.data.music.kugou

import com.asmrhelper.domain.model.music.RemoteChart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.*
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.util.Base64

class KugouMusicSourceTest {
    private val key = "a".repeat(32)
    private fun fake(answer: (HttpUrl) -> String): KugouMusicSource {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            assertTrue(request.url.isHttps)
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body(answer(request.url).toResponseBody()).build()
        }.build()
        return KugouMusicSource(client)
    }

    @Test fun songSearchRetainsSourceAndPaginates() = runBlocking {
        val source = fake { url ->
            assertEquals("茶 & 雨", url.queryParameter("keyword"))
            """{"status":1,"data":{"total":21,"info":[{"hash":"$key","filename":"A - B","duration":60,
                "trans_param":{"union_cover":"http://imge.kugou.com/{size}/abc.jpg"}}]}}"""
        }
        val page = source.songPage("茶 & 雨", null)
        val song = page.rows.single()
        assertEquals("2", page.next)
        assertNull(source.songPage("茶 & 雨", page.next).next)
        assertEquals("kugou", song.sourceId)
        assertEquals("A", song.artist)
        assertEquals("B", song.title)
        assertEquals(60000L, song.durationMs)
        assertEquals("https://imge.kugou.com/400/abc.jpg", song.coverUrl)
    }

    @Test fun fullChartAndRepeatedPageHandling() = runBlocking {
        var repeated = false
        val source = fake { url ->
            val hash = if (repeated || url.queryParameter("page") == "1") key else "b".repeat(32)
            """{"data":{"total":2,"info":[{"hash":"$hash","songname":"One"}]}}"""
        }
        val chart = RemoteChart("8888", "TOP")
        assertEquals(2, source.getChartDetail(chart).first().songs.size)
        repeated = true
        assertTrue(source.getChartDetail(chart).first().songs.isEmpty())
    }

    @Test fun permissionAndMalformedResultsNeverPlay() = runBlocking {
        assertTrue(fake { """{"status":0,"errcode":3,"url":"https://sharefs.kugou.com/song"}""" }
            .getSongUrl(key).first().isEmpty())
        assertTrue(fake { "not json" }.search("a", 1).first().isEmpty())
        assertNull(KugouJson.url("https://kugou.com.invalid/track"))
        assertNull(KugouJson.url("file:///music"))
        assertNull(KugouJson.song(JSONObject("""{"hash":"invalid","songname":"x"}""")))
    }

    @Test fun publicPlaylistKeepsMillisecondsAndStopsAtJsonEnd() {
        val html = """var data=[{"songname":"One","hash":"$key","timelength":120000}], extra = [];"""
        val result = KugouJson.playlist(html).single()
        assertEquals(120000L, result.durationMs)
        assertTrue(KugouJson.playlist("<html></html>").isEmpty())
    }

    @Test fun lyricsAreDecodedAndSorted() {
        val content = Base64.getEncoder().encodeToString("[00:12.50][00:02.50]风\n[00:04.00]雨".toByteArray())
        val result = KugouJson.downloadedLyrics("""{"content":"$content"}""")
        assertEquals(listOf(2500L,4000L,12500L), result.lines.map { it.timeMs })
        assertEquals("雨", result.lines[1].text)
        assertTrue(KugouJson.downloadedLyrics("{}").lines.isEmpty())
    }
}

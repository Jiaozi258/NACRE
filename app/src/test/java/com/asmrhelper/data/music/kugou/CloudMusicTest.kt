package com.asmrhelper.data.music.kugou

import com.asmrhelper.data.music.qq.QqMusicSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.*
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class CloudMusicTest {
    private fun mock(handler: (Request) -> String) = OkHttpClient.Builder().addInterceptor { chain ->
        val request = chain.request()
        Response.Builder().request(request).code(200).message("OK").protocol(Protocol.HTTP_1_1)
            .body(handler(request).toResponseBody()).build()
    }.build()

    @Test fun accountListsAndPrivateTracksAreIndependentOfPublicPreview() = runBlocking {
        val lists = KugouCloud.playlists("123") { page ->
            JSONObject("""{"status":1,"data":{"total":2,"info":[{"listid":$page,"name":"List $page"}]}}""")
        }
        assertEquals(listOf("cloud:123:1","cloud:123:2"), lists?.map { it.id })
        val tracks = KugouCloud.songs { page ->
            val hash = page.toString().repeat(32)
            JSONObject("""{"status":1,"data":{"total":3,"info":[{"fileid":$page,"name":"A - B","hash":"$hash","duration":240}]}}""")
        }
        assertEquals(3, tracks?.size)
        assertEquals(240000L, tracks?.first()?.durationMs)
    }

    @Test fun rejectedOrRepeatedPageDoesNotReturnIncompleteLibrary() = runBlocking {
        assertNull(KugouCloud.playlists("123") {
            JSONObject("""{"status":1,"data":{"total":10,"info":[{"listid":1,"name":"List"}]}}""")
        })
        assertNull(KugouCloud.songs { JSONObject("""{"status":0,"error_code":401}""") })
        assertFalse(KugouCloud.accepted(JSONObject("""{"status":1,"error_code":403}""")))
        assertFalse(KugouCloud.accepted(null))
    }

    @Test fun onlySameDayFreeRequestUsesTheAccountHost() = runBlocking {
        var count = 0
        val api = KugouAccountApi(mock { request ->
            count++
            assertEquals("gateway.kugou.com", request.url.host)
            assertEquals("/youth/v1/recharge/receive_vip_listen_song", request.url.encodedPath)
            assertEquals("2026-01-01",request.url.queryParameter("receive_day"))
            assertEquals("POST",request.method)
            """{"status":0,"error_code":403}"""
        }, "unit-test")
        assertFalse(KugouCloud.accepted(api.daily("42", "example", "2026-01-01")))
        assertEquals(1,count)
    }

    @Test fun qqUsesTheWorkingToplistServiceAndPaginates() = runBlocking {
        val ids = mutableListOf<Int>()
        val source = QqMusicSource(mock { request ->
            val body = Buffer().also { request.body!!.writeTo(it) }.readUtf8()
            val req = JSONObject(body).getJSONObject("req_0")
            assertEquals("/cgi-bin/musicu.fcg",request.url.encodedPath)
            assertEquals("musicToplist.ToplistInfoServer",req.getString("module"))
            if (req.getString("method") == "GetAll") {
                """{"req_0":{"code":0,"data":{"group":[{"toplist":[{"topId":26,"title":"Hot"},{"topId":201,"title":"MV"}]}]}}}"""
            } else {
                val param = req.getJSONObject("param")
                val offset = param.getInt("offset")
                ids.add(param.getInt("topId"))
                """{"req_0":{"code":0,"data":{"data":{"totalNum":51},"songInfoList":[{"mid":"track$offset","name":"Song"}]}}}"""
            }
        })
        assertFalse(source.requiresLogin)
        val chart = source.getCharts().first().single()
        assertEquals(listOf("track0","track50"), source.getChartDetail(chart).first().songs.map { it.id })
        source.getDailyRecommendSongs().first()
        source.getRadio().first()
        assertEquals(listOf(26,26,27,62),ids)
    }

    @Test fun metadataAndTracksComeFromSeparateAlbumServices() = runBlocking {
        val source = QqMusicSource(mock { request ->
            val req = JSONObject(Buffer().also { request.body!!.writeTo(it) }.readUtf8()).getJSONObject("req_0")
            when (req.getString("method")) {
                "GetAlbumDetail" -> """{"req_0":{"data":{"basicInfo":{"publishDate":"2025-02-03","desc":"Intro"}}}}"""
                "GetAlbumSongList" -> """{"req_0":{"data":{"totalNum":1,"songList":[{"songInfo":{"mid":"abc","name":"Track"}}]}}}"""
                else -> """{"req_0":{"data":{"track_info":{"mv":{"vid":"1234abcd"}}}}}"""
            }
        })
        assertEquals("Intro", source.albumInfo("abc")?.description)
        assertEquals("Track", source.getAlbumSongs("abc").first().single().title)
        assertEquals("https://y.qq.com/n/ryqq/mv/1234abcd", source.musicVideo("abc"))
    }
}

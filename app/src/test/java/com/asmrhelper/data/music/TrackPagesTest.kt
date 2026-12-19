package com.asmrhelper.data.music

import com.asmrhelper.domain.model.music.RemoteSong
import com.asmrhelper.data.music.youtube.YoutubeJson
import org.json.JSONObject
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class TrackPagesTest {
    @Test fun arbitraryLengthAndOverlap() = runBlocking {
        val rows=loadTracks { page ->
            val start=(page-1)*19
            TrackPage(List(20) { RemoteSong((start+it).toString(),"track") },page<12)
        }
        assertEquals((0..228).map(Int::toString),rows.map { it.id })
    }

    @Test fun stopIfServerIgnoresPage() = runBlocking {
        var calls=0
        val rows=loadTracks { page ->
            assertTrue(page<=2)
            calls++
            TrackPage(listOf(RemoteSong("1","first")),true)
        }
        assertEquals(2,calls)
        assertEquals(1,rows.size)
    }

    @Test fun findContinuationOnlyInResultActions() {
        val response=JSONObject("""{"contents":[{"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"page2"}}}}]}""")
        assertEquals("page2",YoutubeJson.continuation(response))
        assertNull(YoutubeJson.continuation(JSONObject("""{"token":"unrelated"}""")))
    }
}

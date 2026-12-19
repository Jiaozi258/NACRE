package com.asmrhelper.data.music.qq

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class QqPlaylistTest {
    private fun response(data: String) = """{"code":0,"req_0":{"code":0,"data":$data}}"""
    private fun rows(ids: String) = response("""{"total_song_num":4,"songlist":[$ids]}""")

    @Test fun accountAndCredentialMustBothBePresent() {
        assertFalse(QqMusicJson.loggedIn("uin=o1234"))
        assertFalse(QqMusicJson.loggedIn("uin=o0000; qm_keyst=token"))
        assertTrue(QqMusicJson.loggedIn("uin=o0001234; qm_keyst=token"))
        assertTrue(QqMusicJson.loggedIn("uin=0; wxuin=789; qqmusic_key=token"))
    }

    @Test fun coverUsesAlbumNotSongMid() {
        val song = QqMusicJson.songDetail(response("""{"track_info":{"mid":"track","album":{"mid":"album"}}}"""))
        assertTrue(song?.coverUrl?.endsWith("M000album.jpg") == true)
        assertNull(QqMusicJson.songDetail("""{"req_0":{"code":500003,"data":{"track_info":{"mid":"x"}}}}"""))
    }

    @Test fun createdAndCollectedLists() {
        val items = org.json.JSONArray("""[{"tid":3000000000,"dirName":"One","picUrl":"http://a"},
            {"id":2,"title":"Two"},{"tid":3,"invalid":true},{"tid":2}]""")
        val lists = QqMusicJson.playlists(items)
        assertEquals(listOf("3000000000", "2"), lists.map { it.id })
        assertEquals("https://a", lists.first().coverUrl)
    }

    @Test fun followActualOffsetsAndSkipUnavailableRows() = runBlocking {
        val offsets = mutableListOf<Int>()
        val list = qqPlaylist("1") { offset, _ ->
            offsets.add(offset)
            when (offset) {
                0 -> rows("""{"mid":"a"},{}""")
                2 -> rows("""{"mid":"b"},{"songInfo":{"mid":"c"}}""")
                else -> error("No further pages")
            }
        }
        assertEquals(listOf(0, 2), offsets)
        assertEquals(listOf("a","b","c"), list?.songs?.map { it.id })
    }

    @Test fun rejectPartialQueueOnRepeatedOrFailedPage() = runBlocking {
        val page = rows("""{"mid":"a"}""")
        for (next in listOf(page, "", rows(""))) {
            assertNull(qqPlaylist("1") { offset, _ -> if (offset == 0) page else next })
        }
    }
}

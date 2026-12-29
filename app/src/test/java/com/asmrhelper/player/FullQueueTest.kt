package com.asmrhelper.player

import com.asmrhelper.data.music.netease.NeteaseJson
import com.asmrhelper.data.local.db.entity.*
import com.asmrhelper.domain.model.music.RemoteSong
import com.asmrhelper.ui.discover.remoteQueue
import com.asmrhelper.util.PlaylistStateCodec
import org.junit.Assert.*
import org.junit.Test

class FullQueueTest {
    @Test fun playlistExportKeepsRemoteIdentityAndDropsTemporaryLinks() {
        val online = remoteQueue(listOf(RemoteSong("abc","Song")), "qq").first()
            .copy(id=88, filePath="https://example.org/temporary",album="Album")
        val json = com.asmrhelper.ui.playlist.playlistJson("P", listOf(online, online.copy(sourceId="netease")))
        assertFalse(json.contains("temporary"))
        val tracks = com.asmrhelper.ui.playlist.readPlaylistJson(json).second
        assertEquals(listOf("qq","netease"), tracks.map { it.sourceId })
        assertTrue(tracks.all { it.sourceSongId=="abc" && it.id==0L && it.album=="Album" })
    }

    @Test fun legacyPlaylistRetainsPathsAndRejectsMissingRemoteIds() {
        val json = """{"playlist":{"name":"P","audios":[{"title":"T","filePath":"/music"}]}}"""
        assertEquals("/music",com.asmrhelper.ui.playlist.readPlaylistJson(json).second.single().filePath)
        assertTrue(runCatching { com.asmrhelper.ui.playlist.readPlaylistJson(json.replace("/music","")) }.isFailure)
    }

    @Test fun radioMergesEachTrackOnceWithoutMixingPlatformIds() {
        val a = RemoteSong("42","A",sourceId="netease")
        val (first, other) = remoteQueue(listOf(a,a.copy(sourceId="qq")), "qq")
        val original = listOf(first)
        val merged = mergeRadioBatch(original, listOf(first, other, other))
        assertEquals(listOf(first,other), merged)
        assertSame(merged, mergeRadioBatch(merged, listOf(other,first)))
        assertSame(original, mergeRadioBatch(original, emptyList()))
    }

    @Test fun everySelectionKeepsEveryRowIncludingTheTail() {
        val songs = List(1003) { RemoteSong("song-$it", "Track $it") }
        val queue = remoteQueue(songs, "qq")
        assertEquals(songs.map { it.id }, queue.map { it.sourceSongId })
        assertTrue(queue.all { it.filePath.isEmpty() && it.sourceId == "qq" })
        val restored = PlaylistStateCodec.decode(PlaylistStateCodec.encode(queue))
        for (i in listOf(0,49,50,51,999,1002)) {
            val playing = queue[i].copy(filePath = "https://example.org/play")
            assertEquals(i, locateTrack(queue, playing, i))
            assertEquals(i, locateTrack(restored, playing))
        }
    }

    @Test fun duplicatesAndIdenticalUrlsKeepSourceAndPosition() {
        val a = RemoteSong("42","A",sourceId="netease")
        val b = a.copy(sourceId="qq")
        val queue = remoteQueue(listOf(a,b,a),"qq")
        assertEquals(1,locateTrack(queue,queue[1].copy(filePath="example"),0))
        assertEquals(2,locateTrack(queue,queue[2].copy(filePath="example"),2))
        assertEquals(2,locateTrack(queue,queue[2]))
        assertEquals(-1,locateTrack(queue,queue[1].copy(sourceSongId="missing")))
    }

    @Test fun localFilesWithZeroIdAreNotInterchangeable() {
        val first = remoteQueue(listOf(RemoteSong("a","A")), "qq").first()
            .copy(sourceId="",sourceSongId=null,filePath="/one")
        val second = first.copy(filePath="/two")
        assertEquals(1,locateTrack(listOf(first,second),second.copy(),0))
    }

    @Test fun partialNeteaseDetailsUseOriginalOrderEvenWhenResponseIsReordered() {
        val payload = """{"playlist":{"trackIds":[{"id":8},{"id":5},{"id":7},{"id":8}],"tracks":[{"id":8,"name":"A"}]}}"""
        val ids = NeteaseJson.playlistIds(payload)
        val preview = NeteaseJson.parsePlaylistDetail(payload)!!.songs
        val batch = NeteaseJson.songBatch("""{"songs":[{"id":7,"name":"C"},{"id":5,"name":"B"}]}""")
        assertEquals(listOf("8","5","7","8"),NeteaseJson.playlistOrder(ids,preview+batch).map { it.id })
        assertEquals(preview,NeteaseJson.playlistOrder(emptyList(),preview))
    }

    @Test fun playbackHistoryRefreshesExpiredLinksAndPreservesOldFiles() {
        val song = remoteQueue(listOf(RemoteSong("a:b","A",sourceId="qq",album="D",publishTime=123L)),"qq")
            .single().copy(filePath="https://example.org/expired")
        val path=song.historyPath()
        assertFalse(path.contains("expired"))
        val row=PlayHistoryEntity(audioTitle="A",audioArtist="",filePath=path,album="D")
        val restored=row.historyAudio()
        assertEquals("",restored.filePath)
        assertEquals("a:b",restored.sourceSongId)
        assertEquals("qq",restored.sourceId)
        val queued=PlaylistStateCodec.decode(PlaylistStateCodec.encode(listOf(restored))).single()
        assertEquals("D",queued.album)
        assertEquals(123L,queued.publishTime)
        for (old in listOf("/music/one.wav","content://file/24","https://example.org/old")) {
            assertEquals(old,row.copy(filePath=old).historyAudio().filePath)
        }
    }
}

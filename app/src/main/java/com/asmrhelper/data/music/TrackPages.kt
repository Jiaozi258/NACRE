package com.asmrhelper.data.music

import com.asmrhelper.domain.model.music.RemoteSong
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class TrackPage(val songs:List<RemoteSong>, val more:Boolean)

/** Advance by the server page, independent of how many unavailable rows were filtered locally. */
internal suspend fun loadTracks(fetch:suspend (Int)->TrackPage): List<RemoteSong> {
    val tracks = linkedMapOf<Pair<String,String>,RemoteSong>()
    var page=1
    while(true) {
        currentCoroutineContext().ensureActive()
        val result=fetch(page)
        val before=tracks.size
        for (song in result.songs) if (song.id.isNotBlank()) tracks.putIfAbsent(song.sourceId to song.id,song)
        if (!result.more || tracks.size==before) break
        page++
    }
    return tracks.values.toList()
}

package com.asmrhelper.data.music.qq

import com.asmrhelper.domain.model.music.RemotePlaylist
import com.asmrhelper.domain.model.music.RemoteSong
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Advance by raw rows, even when QQ caps the page size or a song is unavailable. */
internal suspend fun qqPlaylist(id: String, fetch: suspend (Int, Int) -> String): RemotePlaylist? {
    val songs = linkedMapOf<String, RemoteSong>()
    var info = RemotePlaylist(id, "")
    var offset = 0
    val limit = 100
    var total = -1
    while (true) {
        currentCoroutineContext().ensureActive()
        val data = QqMusicJson.data(fetch(offset, limit)) ?: return null
        if (offset == 0) {
            info = data.optJSONObject("dirinfo")?.let { QqMusicJson.playlistInfo(it, id) } ?: info
        }
        val rows = data.optJSONArray("songlist") ?: return null
        total = data.optInt("total_song_num", total)
        val before = songs.size
        val parsed = QqMusicJson.playlistTracks(rows)
        parsed.forEach { songs.putIfAbsent(it.id, it) }
        if (parsed.isNotEmpty() && songs.size == before) return null
        offset += rows.length()
        val more = when {
            total > 0 -> offset < total
            data.has("hasmore") -> data.optBoolean("hasmore") || data.optInt("hasmore") == 1
            else -> rows.length() >= limit
        }
        if (!more) return info.copy(songs = songs.values.toList())
        if (rows.length() == 0 || (total <= 0 && parsed.isEmpty())) return null
    }
}

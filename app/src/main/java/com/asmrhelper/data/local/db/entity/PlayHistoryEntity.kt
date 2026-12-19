package com.asmrhelper.data.local.db.entity

import com.asmrhelper.data.music.isRemoteSong
import com.asmrhelper.domain.model.Audio
import org.json.JSONArray
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "play_history")
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val audioTitle: String,
    val audioArtist: String,
    val filePath: String,
    val playedAt: Long = System.currentTimeMillis(),
    val durationMs: Long = 0L,
    val album: String = ""
)

// The path column also accepts a versioned remote reference. Old file/URL rows remain readable.
private const val REMOTE = "nacre:track:v1:"
internal fun Audio.historyPath():String {
    if (!isRemoteSong()) return filePath
    return REMOTE + JSONArray().put(sourceId).put(sourceSongId ?: id.toString())
        .put(coverUrl.orEmpty()).put(publishTime).toString()
}

internal fun PlayHistoryEntity.historyAudio():Audio {
    val local = Audio(title=audioTitle,artist=audioArtist,filePath=filePath,durationMs=durationMs,album=album)
    if (!filePath.startsWith(REMOTE)) return local
    return runCatching {
        val data=JSONArray(filePath.removePrefix(REMOTE))
        val song=data.getString(1)
        local.copy(id=song.toLongOrNull() ?: 0L,filePath="",sourceId=data.getString(0),sourceSongId=song,
            coverUrl=data.optString(2).ifBlank { null },publishTime=data.optLong(3))
    }.getOrDefault(local)
}

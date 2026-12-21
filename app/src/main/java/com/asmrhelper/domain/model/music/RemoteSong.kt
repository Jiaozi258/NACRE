package com.asmrhelper.domain.model.music

/** 在线平台歌曲，由「音源地址」返回并归一化。 */
data class RemoteSong(
    val id: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val durationMs: Long = 0L,
    val coverUrl: String? = null,
    val sourceId: String = "",
    /** 发行时间（毫秒时间戳，拿不到为 0）。 */
    val publishTime: Long = 0L
)

/** 单行歌词。 */
data class RemoteLyricLine(val timeMs: Long, val text: String)

/** 归一化后的歌词：带时间戳的行 + 原始文本 + 逐词歌词原文（yrc，可为空）。
 *  [translatedLines] 为翻译（网易云 tlyric）、[romanizedLines] 为谐音/罗马音（romalrc）。 */
data class RemoteLyric(
    val lines: List<RemoteLyricLine> = emptyList(),
    val rawText: String = "",
    val yrc: String = "",
    val translatedLines: List<RemoteLyricLine> = emptyList(),
    val romanizedLines: List<RemoteLyricLine> = emptyList()
)

/** 在线歌单。 */
data class RemotePlaylist(
    val id: String,
    val name: String,
    val coverUrl: String? = null,
    val songs: List<RemoteSong> = emptyList(),
    val publicTrackCount: Int? = null
)

/** 排行榜。 */
data class RemoteChart(
    val id: String,
    val name: String,
    val songs: List<RemoteSong> = emptyList(),
    val coverUrl: String? = null
)

/** 在线歌手/艺人。 */
data class RemoteArtist(
    val id: String,
    val name: String,
    val coverUrl: String? = null
)

/** 在线专辑。 */
data class RemoteAlbum(
    val id: String,
    val name: String,
    val artist: String = "",
    val coverUrl: String? = null,
    val songs: List<RemoteSong> = emptyList()
)

data class AlbumInfo(
    val released: String = "",
    val company: String = "",
    val language: String = "",
    val type: String = "",
    val description: String = ""
)

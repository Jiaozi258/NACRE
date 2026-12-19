package com.asmrhelper.data.music.kugou

import com.asmrhelper.domain.model.music.*
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.URI

internal object KugouJson {
    private val hash = Regex("[a-fA-F0-9]{32}")
    private val time = Regex("""\[(\d{1,4}):(\d{1,2}(?:\.\d+)?)\]""")
    private val markup = Regex("</?(?:em|emph|strong|b)>", RegexOption.IGNORE_CASE)

    fun valid(id: String) = hash.matches(id)

    fun body(raw: String): JSONObject? = runCatching {
        JSONObject(raw).takeIf { it.optInt("status", 1) == 1 && it.optInt("errcode", 0) == 0 }
    }.getOrNull()

    fun rows(array: JSONArray?): List<JSONObject> =
        if (array == null) emptyList() else (0 until array.length()).mapNotNull { array.optJSONObject(it) }

    fun text(row: JSONObject, vararg names: String): String =
        names.firstNotNullOfOrNull { key ->
            if (row.isNull(key)) null else row.optString(key).trim().takeIf { it.isNotEmpty() }
        }?.replace(markup, "").orEmpty()

    fun url(raw: String): String? = runCatching {
        val value = raw.replace("{size}", "400").replaceFirst(Regex("^http://"), "https://")
        val uri = URI(value)
        val host = uri.host?.lowercase() ?: return null
        value.takeIf { uri.scheme == "https" && uri.userInfo == null &&
            (host.endsWith(".kugou.com") || host.endsWith(".kgimg.com") || host.endsWith(".kugou.net")) }
    }.getOrNull()

    fun cover(row: JSONObject): String? =
        url(row.optJSONObject("trans_param")?.optString("union_cover").orEmpty())
            ?: url(text(row, "album_img", "imgurl", "imgUrl", "img_cover"))

    fun song(row: JSONObject, playlist: Boolean = false): RemoteSong? {
        val id = text(row, "hash", "req_hash").uppercase()
        if (!valid(id)) return null
        val file = text(row, "filename", "fileName")
        val title = text(row, "songname", "songName", "audio_name").ifBlank { file.substringAfter(" - ") }
        if (title.isBlank()) return null
        val singer = text(row, "singername", "singerName", "author_name").ifBlank { file.substringBefore(" - ", "") }
        val duration = if (playlist) row.optLong("timelength", row.optLong("duration"))
            else row.optLong("duration", row.optLong("timeLength")) * 1000L
        return RemoteSong(id, title, singer, text(row, "album_name", "albumname"),
            duration.coerceAtLeast(0), cover(row), "kugou")
    }

    fun playlist(html: String): List<RemoteSong> {
        val start = Regex("""\bvar\s+data\s*=\s*(?=\[)""").find(html) ?: return emptyList()
        val tracks = runCatching { JSONTokener(html.substring(start.range.last + 1)).nextValue() as? JSONArray }.getOrNull()
        return rows(tracks).mapNotNull { song(it, playlist = true) }
    }

    fun downloadedLyrics(response: String): RemoteLyric = runCatching {
        val content = JSONObject(response).getString("content")
        lyrics(String(java.util.Base64.getMimeDecoder().decode(content), Charsets.UTF_8))
    }.getOrDefault(RemoteLyric())

    fun lyrics(raw: String): RemoteLyric {
        val lines = raw.lineSequence().flatMap { line ->
            val matches = time.findAll(line).toList()
            val label = matches.lastOrNull()?.let { line.substring(it.range.last + 1).trim() }.orEmpty()
            if (label.isEmpty()) emptyList() else matches.map { m ->
                val ms = m.groupValues[1].toLong() * 60000 + (m.groupValues[2].toDouble() * 1000).toLong()
                RemoteLyricLine(ms, label)
            }
        }.sortedBy { it.timeMs }.toList()
        return if (lines.isEmpty()) RemoteLyric() else RemoteLyric(lines, raw)
    }
}

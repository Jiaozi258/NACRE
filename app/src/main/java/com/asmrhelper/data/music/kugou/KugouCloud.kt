package com.asmrhelper.data.music.kugou

import com.asmrhelper.domain.model.music.RemotePlaylist
import com.asmrhelper.domain.model.music.RemoteSong
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONObject

internal object KugouCloud {
    fun accepted(result: JSONObject?): Boolean = result != null &&
        result.optInt("status") == 1 && result.optInt("error_code", 0) == 0 &&
        result.optInt("errcode", 0) == 0

    fun listRows(result: JSONObject?) = rows(result, listOf("info", "list", "lists", "playlists"))
    private fun rows(result: JSONObject?, fields: List<String>): JSONArray? {
        if (!accepted(result)) return null
        val data = result?.optJSONObject("data") ?: return result?.optJSONArray("data")
        return fields.firstNotNullOfOrNull { data.optJSONArray(it) }
    }

    private suspend fun <T> collectPages(
        fetch: suspend (Int) -> JSONObject?, tracks: Boolean, convert: (JSONObject) -> T?
    ): List<T>? {
        val values = mutableListOf<T>()
        val seen = mutableSetOf<String>()
        var page = 1
        var received = 0
        while (true) {
            currentCoroutineContext().ensureActive()
            val result = fetch(page)
            val data = result?.optJSONObject("data")
            val array = (if (tracks) rows(result, listOf("info","list","songs","files","file_list"))
                else listRows(result)) ?: return null
            val raw = KugouJson.rows(array)
            val total = data?.optInt("total", data.optInt("count", -1)) ?: -1
            if (raw.isEmpty()) return if (total > received) null else values
            val signature = raw.joinToString("|") { KugouJson.text(it, "fileid","hash","listid","id","name") }
            if (!seen.add(signature)) return null
            values.addAll(raw.mapNotNull(convert))
            received += array.length()
            val more = when {
                total > 0 -> received < total
                data?.has("has_more") == true -> data.optInt("has_more") == 1 || data.optBoolean("has_more")
                else -> array.length() >= (if (tracks) 100 else 30)
            }
            if (!more) return values
            page++
        }
    }

    suspend fun playlists(uid: String, fetch: suspend (Int) -> JSONObject?): List<RemotePlaylist>? =
        collectPages(fetch, false) { row ->
            val id = row.optLong("listid", -1)
            val name = KugouJson.text(row, "name", "listname", "specialname", "title")
            if (id < 0 || name.isBlank() || row.optInt("is_del") == 1) null else {
                val cover = KugouJson.url(KugouJson.text(row,"pic","img","cover","picurl","imgurl","flexible_cover"))
                RemotePlaylist("cloud:$uid:$id", name, cover, publicTrackCount = row.optInt("count").takeIf { it > 0 })
            }
        }?.distinctBy { it.id }

    suspend fun songs(fetch: suspend (Int) -> JSONObject?): List<RemoteSong>? =
        collectPages(fetch, true) { row ->
            val data = row.optJSONObject("audio_info") ?: row.optJSONObject("songinfo") ?: row
            if (data.optString("filename").isBlank()) data.put("filename", KugouJson.text(row, "name","file_name"))
            if (data.optString("hash").isBlank()) data.put("hash", KugouJson.text(row, "hash", "filehash"))
            val ms = data.optLong("timelength", data.optLong("duration"))
            KugouJson.song(data, playlist = true)?.copy(durationMs = if (ms in 1..9999) ms * 1000 else ms,
                coverUrl = KugouJson.cover(data) ?: KugouJson.url(KugouJson.text(row, "cover","pic")))
        }
}

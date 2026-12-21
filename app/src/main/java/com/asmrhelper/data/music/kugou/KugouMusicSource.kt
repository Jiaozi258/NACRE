package com.asmrhelper.data.music.kugou

import com.asmrhelper.R
import com.asmrhelper.domain.model.music.AlbumInfo
import com.asmrhelper.domain.model.music.*
import com.asmrhelper.domain.music.MusicSource
import com.asmrhelper.domain.music.SongPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException

class KugouMusicSource(
    private val client: OkHttpClient,
    context: android.content.Context? = null,
    initial: MusicLogin = MusicLogin(),
    save: (MusicLogin) -> Unit = {}
) : MusicSource, com.asmrhelper.domain.music.QrLogin {
    internal val account = context?.let { KugouAccount(it.applicationContext, client, initial, save) }
    override val id = "kugou"
    override val displayNameRes = R.string.source_kugou
    override val requiresLogin = false
    override val isLoggedIn = account?.connected?.asStateFlow() ?: MutableStateFlow(false).asStateFlow()
    override fun loginByQr() = account?.authorize() ?: flowOf(com.asmrhelper.domain.music.QrStep.Failed)
    override suspend fun resolveAccountNickname() = account?.nickname.orEmpty()
    override fun getUserPlaylists() = flow { emit(account?.playlists().orEmpty()) }
    override fun loginAccount(username: String, password: String) =
        flowOf(Result.failure<Unit>(UnsupportedOperationException()))
    override fun importLogin(cookie: String, nickname: String) = Unit
    override fun logout() { account?.logout() }

    private suspend fun get(url: String, vararg params: Pair<String, String>) = withContext(Dispatchers.IO) {
        val target = url.toHttpUrl().newBuilder()
        for ((name, value) in params) target.addQueryParameter(name, value)
        val request = Request.Builder().url(target.build())
            .header("User-Agent", "NACRE/${com.asmrhelper.BuildConfig.VERSION_NAME} (Android)")
            .header("Referer", "https://www.kugou.com/")
            .build()
        try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) response.body?.string().orEmpty() else ""
            }
        } catch (_: IOException) {
            ""
        }
    }

    private suspend fun catalog(path: String, vararg params: Pair<String, String>) =
        withContext(Dispatchers.Default) {
            KugouJson.body(get("https://mobiles.kugou.com/api/v3/$path", *params))
        }

    // Search results can contain a video ID even when the audio is not available to guests.
    private val videos = java.util.Collections.synchronizedMap(object : LinkedHashMap<String, String>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > 512
    })

    private fun track(row: JSONObject): RemoteSong? {
        val song = KugouJson.song(row) ?: return null
        row.optString("mvhash").takeIf(KugouJson::valid)?.let { videos[song.id] = it }
        return song
    }

    private suspend fun query(kind: String, keyword: String, page: Int = 1) =
        catalog("search/$kind", "keyword" to keyword.trim(), "page" to page.toString(), "pagesize" to "20")

    override suspend fun songPage(keyword: String, cursor: String?): SongPage {
        val page = cursor?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val data = query("song", keyword, page)?.optJSONObject("data") ?: return SongPage(emptyList(), null)
        val rows = KugouJson.rows(data.optJSONArray("info"))
        val more = rows.isNotEmpty() && page * 20 < data.optInt("total")
        return SongPage(rows.mapNotNull(::track), if (more) (page + 1).toString() else null)
    }

    override fun search(keyword: String, page: Int) = flow { emit(songPage(keyword, page.toString()).rows) }

    override fun searchAlbums(keyword: String) = flow {
        val data = query("album", keyword)?.optJSONObject("data")
        emit(KugouJson.rows(data?.optJSONArray("info")).mapNotNull {
            val key = it.optLong("albumid").takeIf { value -> value > 0 } ?: return@mapNotNull null
            RemoteAlbum(key.toString(), KugouJson.text(it, "albumname"), KugouJson.text(it, "singername"), KugouJson.cover(it))
        }.distinctBy { it.id })
    }

    override fun searchArtists(keyword: String) = flow {
        emit(KugouJson.rows(query("singer", keyword)?.optJSONArray("data")).mapNotNull {
            val key = it.optLong("singerid").takeIf { value -> value > 0 } ?: return@mapNotNull null
            RemoteArtist(key.toString(), KugouJson.text(it, "singername"), KugouJson.cover(it))
        }.distinctBy { it.id })
    }

    override fun searchPlaylists(keyword: String) = flow {
        val data = query("special", keyword)?.optJSONObject("data")
        emit(KugouJson.rows(data?.optJSONArray("info")).mapNotNull {
            val key = it.optLong("specialid").takeIf { value -> value > 0 } ?: return@mapNotNull null
            RemotePlaylist(key.toString(), KugouJson.text(it, "specialname"), KugouJson.cover(it),
                publicTrackCount = it.optInt("songcount").takeIf { count -> count > 0 })
        }.distinctBy { it.id })
    }

    override fun getPlaylist(playlistId: String) = flow {
        if (playlistId.startsWith("cloud:")) {
            account?.playlist(playlistId)?.let { emit(it) }
            return@flow
        }
        val number = playlistId.toLongOrNull() ?: return@flow
        val html = get("https://www.kugou.com/yy/special/single/$number.html")
        val tracks = withContext(Dispatchers.Default) { KugouJson.playlist(html) }
        emit(RemotePlaylist(playlistId, html.substringAfter("<title>", "").substringBefore("_").take(120), songs = tracks))
    }

    override fun getCharts() = flow {
        val data = catalog("rank/list", "withsong" to "0", "version" to "9108")?.optJSONObject("data")
        emit(KugouJson.rows(data?.optJSONArray("info")).mapNotNull {
            val key = it.optLong("rankid").takeIf { value -> value > 0 } ?: return@mapNotNull null
            RemoteChart(key.toString(), KugouJson.text(it, "rankname"), coverUrl = KugouJson.cover(it))
        }.distinctBy { it.id })
    }

    private suspend fun tracks(kind: String, key: String, firstPage: Boolean = false): List<RemoteSong> =
        withContext(Dispatchers.Default) {
            val results = linkedMapOf<String, RemoteSong>()
            var page = 1
            var count = 0
            var total: Int
            do {
                currentCoroutineContext().ensureActive()
                val data = catalog("$kind/song", "${kind}id" to key, "page" to page.toString(), "pagesize" to "50")
                    ?.optJSONObject("data") ?: return@withContext emptyList()
                val rows = KugouJson.rows(data.optJSONArray("info"))
                total = data.optInt("total")
                val before = results.size
                rows.mapNotNull(::track).forEach { results.putIfAbsent(it.id, it) }
                if (before == results.size) return@withContext emptyList()
                count += rows.size
                page++
            } while (!firstPage && count < total)
            results.values.toList()
        }

    override fun getRecommendations() = flow { emit(tracks("rank", "6666", firstPage = true)) }
    override fun getChartDetail(chart: RemoteChart) = flow {
        emit(RemotePlaylist(chart.id, chart.name, chart.coverUrl, tracks("rank", chart.id)))
    }
    override suspend fun albumInfo(albumId: String): AlbumInfo? {
        val data = catalog("album/info", "albumid" to albumId)?.optJSONObject("data") ?: return null
        return AlbumInfo(released = KugouJson.text(data, "publishtime").substringBefore(" "),
            company = KugouJson.text(data, "company"), language = KugouJson.text(data, "language"),
            description = KugouJson.text(data, "intro"))
    }

    override suspend fun musicVideo(songId: String): String? {
        val mv = videos[songId.uppercase()] ?: info(songId)?.optString("mvhash") ?: return null
        return if (KugouJson.valid(mv)) "https://www.kugou.com/mvweb/html/mv_$mv.html" else null
    }

    override fun getAlbumSongs(albumId: String) = flow { emit(tracks("album", albumId)) }
    override fun getArtistSongs(artistId: String) = flow { emit(tracks("singer", artistId)) }
    override suspend fun checkConnection() = account?.verify() == true

    private suspend fun info(hash: String): JSONObject? {
        if (!KugouJson.valid(hash)) return null
        return KugouJson.body(get("https://m.kugou.com/app/i/getSongInfo.php",
            "cmd" to "playInfo", "hash" to hash))
    }

    override fun getSongUrl(songId: String, quality: String) = flow {
        val data = info(songId)
        emit(KugouJson.url(data?.optString("url").orEmpty()).orEmpty())
    }

    override fun getSongDetail(songId: String): Flow<RemoteSong> = flow {
        info(songId)?.let { KugouJson.song(it) }?.let { emit(it) }
    }

    override fun getCoverUrl(songId: String) = flow {
        emit(info(songId)?.let(KugouJson::cover).orEmpty())
    }

    override fun getLyric(songId: String) = flow {
        if (!KugouJson.valid(songId)) emit(RemoteLyric())
        else {
            val result = get("https://lyrics.kugou.com/search", "ver" to "1", "man" to "yes",
                "client" to "pc", "hash" to songId)
            val options = runCatching { JSONObject(result).optJSONArray("candidates") }.getOrNull()
            for (row in KugouJson.rows(options).take(2)) {
                val key = row.optString("accesskey")
                val lyricId = row.optString("id")
                if (key.isBlank() || lyricId.isBlank()) continue
                val response = get("https://lyrics.kugou.com/download", "ver" to "1", "client" to "pc",
                    "id" to lyricId, "accesskey" to key, "fmt" to "lrc", "charset" to "utf8")
                val lyric = KugouJson.downloadedLyrics(response)
                if (lyric.lines.isNotEmpty()) {
                    emit(lyric)
                    return@flow
                }
            }
            emit(RemoteLyric())
        }
    }
}

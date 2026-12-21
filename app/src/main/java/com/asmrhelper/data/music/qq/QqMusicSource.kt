package com.asmrhelper.data.music.qq

import com.asmrhelper.data.music.loadTracks
import com.asmrhelper.data.music.TrackPage
import com.asmrhelper.R
import com.asmrhelper.domain.model.music.AlbumInfo
import com.asmrhelper.domain.model.music.RemoteAlbum
import com.asmrhelper.domain.model.music.RemoteChart
import com.asmrhelper.domain.model.music.RemoteLyric
import com.asmrhelper.domain.model.music.RemotePlaylist
import com.asmrhelper.domain.model.music.RemoteSong
import com.asmrhelper.domain.music.MusicSource
import com.asmrhelper.domain.music.WebLoginConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/** QQ 音乐公开曲库和账号歌单。 */
class QqMusicSource(
    private val client: OkHttpClient,
    persistedCookie: String = "",
    persistedNickname: String = "",
    private val onLoginChanged: (cookie: String, nickname: String, loginTime: Long) -> Unit = { _, _, _ -> }
) : MusicSource {

    override val id: String = "qq"
    override val requiresLogin = false
    override val displayNameRes: Int = R.string.source_qq

    @Volatile private var cookie: String = persistedCookie
    private var nickname: String = persistedNickname

    private val _isLoggedIn = MutableStateFlow(hasLoginCookie(persistedCookie))
    override val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private fun hasLoginCookie(c: String) = QqMusicJson.loggedIn(c)

    // QQ 音乐登录必须用桌面 UA：移动 UA 下 y.qq.com 会跳到 App 下载页/报错；
    // 桌面 UA 才会渲染顶部「登录」按钮，扫码后 Cookie（uin/qm_keyst/qqmusic_key）落在 y.qq.com。
    override val webLogin: WebLoginConfig =
        WebLoginConfig(
            "https://y.qq.com/",
            "https://y.qq.com",
            setOf("qm_keyst", "qqmusic_key"),
            companionKeys = setOf("uin", "wxuin", "login_type", "psrf_qqunionid", "euin"),
            userAgent = USER_AGENT,
            hintRes = R.string.login_qq_hint
        )

    override fun search(keyword: String, page: Int): Flow<List<RemoteSong>> = flow {
        val param = JSONObject()
            .put("searchid", "12345678901234567890")
            .put("query", keyword)
            .put("search_type", 0)
            .put("page_num", 30)
            .put("page_id", page)
            .put("highlight", 1)
            .put("grp", 1)
        emit(QqMusicJson.parseSearch(post("music.adaptor.SearchAdaptor", "do_search_v2", param)))
    }

    override fun searchAlbums(keyword: String): Flow<List<RemoteAlbum>> = flow {
        val param = JSONObject()
            .put("searchid", "12345678901234567890")
            .put("query", keyword)
            .put("search_type", 2)
            .put("page_num", 30)
            .put("page_id", 1)
            .put("highlight", 1)
            .put("grp", 1)
        val albums = QqMusicJson.parseAlbumSearch(post("music.adaptor.SearchAdaptor", "do_search_v2", param))
        if (albums.isNotEmpty()) emit(albums)
        else {
            param.put("search_type", 0).put("highlight", 0)
            emit(QqMusicJson.albumsFromSongs(post("music.adaptor.SearchAdaptor", "do_search_v2", param)))
        }
    }

    override suspend fun albumInfo(albumId: String): AlbumInfo? {
        val data = QqMusicJson.data(post("music.musichallAlbum.AlbumInfoServer", "GetAlbumDetail",
            JSONObject().put("albumMid", albumId))) ?: return null
        val basic = data.optJSONObject("basicInfo") ?: return null
        return AlbumInfo(basic.optString("publishDate"), data.optJSONObject("company")?.optString("name").orEmpty(),
            basic.optString("language"), basic.optString("albumType"), basic.optString("desc"))
    }

    override suspend fun musicVideo(songId: String): String? {
        val data = QqMusicJson.data(post("music.pf_song_detail_svr", "get_song_detail_yqq",
            JSONObject().put("song_mid", songId)))
        val vid = data?.optJSONObject("track_info")?.optJSONObject("mv")?.optString("vid").orEmpty()
        return if (vid.matches(Regex("[a-zA-Z0-9]{6,32}"))) "https://y.qq.com/n/ryqq/mv/$vid" else null
    }

    override fun getAlbumSongs(albumId: String) = flow {
        emit(loadTracks { page ->
            val offset = (page - 1) * 50
            val params = JSONObject().put("albumMid", albumId).put("begin", offset).put("num", 50).put("order", 2)
            val raw = post("music.musichallAlbum.AlbumSongList", "GetAlbumSongList", params)
            val tracks = QqMusicJson.parseAlbumSongs(raw)
            TrackPage(tracks, offset + 50 < (QqMusicJson.data(raw)?.optInt("totalNum") ?: 0))
        })
    }

    override fun getSongUrl(songId: String, quality: String): Flow<String> = flow {
        // 免登录可拿免费歌地址；VIP/绿钻歌返回 result=104003 → 空串。
        // 音质档位 → QQ filename 前缀（M500=标准 mp3、M800=320k mp3、F000=flac），
        // 首选档拿不到则逐档回退，最后退回标准 mp3。
        val prefixes = buildList {
            qualityPrefix(quality)?.let(::add)
            add("M800"); add("M500"); add("F000")
        }.distinct()
        val result = prefixes.firstNotNullOfOrNull { prefix ->
            val param = JSONObject()
                .put("uin", QqMusicJson.uin(cookie).ifBlank { "0" })
                .put("guid", "10000")
                .put("songmid", JSONArray().put(songId))
                .put("filename", JSONArray().put("$prefix$songId$songId" + if (prefix == "F000") ".flac" else ".mp3"))
                .put("songtype", JSONArray().put(0))
                .put("loginflag", 1)
                .put("platform", "20")
            QqMusicJson.parseSongUrl(post("music.vkey.GetVkey", "UrlGetVkey", param)).ifBlank { null }
        }
        emit(result ?: "")
    }

    /** 音质档位 → QQ filename 前缀；未知档位返回 null（走默认回退链）。 */
    private fun qualityPrefix(quality: String): String? = when (quality) {
        "standard" -> "M500"
        "higher", "excellent" -> "M800"
        "lossless" -> "F000"
        else -> null
    }

    override fun getLyric(songId: String): Flow<RemoteLyric> = flow {
        val param = JSONObject()
            .put("songMid", songId)
            .put("crypt", 0)
            .put("lrc_t", 0)
            .put("qrc", 0)
            .put("roma", 0)
            .put("trans", 0)
        emit(QqMusicJson.parseLyric(post("music.musichallSong.PlayLyricInfo", "GetPlayLyricInfo", param)))
    }

    private suspend fun songDetail(mid: String) = QqMusicJson.songDetail(
        post("music.pf_song_detail_svr", "get_song_detail_yqq", JSONObject().put("song_mid", mid))
    )

    override fun getCoverUrl(songId: String): Flow<String> = flow {
        emit(songDetail(songId)?.coverUrl.orEmpty())
    }

    override fun getSongDetail(songId: String): Flow<RemoteSong> = flow {
        songDetail(songId)?.let { emit(it) }
    }

    override fun searchPlaylists(keyword: String): Flow<List<RemotePlaylist>> = flow {
        val param = JSONObject().put("query", keyword).put("search_type", 3)
            .put("page_num", 30).put("page_id", 1).put("highlight", 0)
        val body = QqMusicJson.data(post("music.adaptor.SearchAdaptor", "do_search_v2", param))
            ?.optJSONObject("body")
        emit(QqMusicJson.playlists(body?.let {
            QqMusicJson.searchItems(it, "item_songlist") ?: QqMusicJson.searchItems(it, "item_playlist")
        }))
    }

    private suspend fun myPlaylists() = QqMusicJson.data(post(
        "music.musicasset.PlaylistBaseRead", "GetPlaylistByUin", JSONObject().put("uin", QqMusicJson.uin(cookie))
    ))?.optJSONArray("v_playlist")

    override suspend fun checkConnection() = isLoggedIn.value && myPlaylists() != null

    override fun getUserPlaylists(): Flow<List<RemotePlaylist>> = flow {
        val owner = cookie
        if (!hasLoginCookie(owner)) {
            emit(emptyList())
            return@flow
        }
        val lists = QqMusicJson.playlists(myPlaylists()).toMutableList()
        val seen = lists.mapTo(mutableSetOf()) { it.id }
        val euin = com.asmrhelper.util.Cookies.select(owner, setOf("euin")).substringAfter('=', "")
        var offset = 0
        while (euin.isNotBlank() && owner == cookie) {
            val param = JSONObject().put("uin", euin).put("offset", offset).put("size", 50)
            val data = QqMusicJson.data(post("music.musicasset.PlaylistFavRead", "CgiGetPlaylistFavInfo", param)) ?: break
            val rows = data.optJSONArray("v_list") ?: break
            val next = QqMusicJson.playlists(rows).filter { seen.add(it.id) }
            if (next.isEmpty()) break
            lists.addAll(next)
            offset += rows.length()
            if (offset >= data.optInt("total", Int.MAX_VALUE) || data.optInt("hasmore", 1) == 0) break
        }
        emit(if (owner == cookie) lists else emptyList())
    }

    override fun getPlaylist(playlistId: String): Flow<RemotePlaylist> = flow {
        val id = playlistId.toLongOrNull() ?: return@flow
        qqPlaylist(playlistId) { offset, limit ->
            val param = JSONObject().put("disstid", id).put("dirid", 0).put("tag", true)
                .put("song_begin", offset).put("song_num", limit).put("userinfo", true)
                .put("orderlist", true).put("onlysonglist", false)
            post("music.srfDissInfo.DissInfo", "CgiGetDiss", param)
        }?.let { emit(it) }
    }

    private suspend fun chartPage(id: Int, page: Int): TrackPage {
        val offset = (page - 1) * 50
        val param = JSONObject().put("topId", id).put("offset", offset).put("num", 50)
        val raw = post("musicToplist.ToplistInfoServer", "GetDetail", param)
        val rows = QqMusicJson.parseChartSongs(raw)
        val total = QqMusicJson.data(raw)?.optJSONObject("data")?.optInt("totalNum") ?: 0
        return TrackPage(rows, if (total > 0) offset + 50 < total else rows.size == 50)
    }

    override fun getRecommendations() = flow { emit(chartPage(26, 1).songs) }
    override fun getDailyRecommendSongs() = flow { emit(chartPage(27, 1).songs) }
    override fun getRadio() = flow { emit(chartPage(62, 1).songs) }

    override fun getChartDetail(chart: RemoteChart): Flow<RemotePlaylist> = flow {
        val id = chart.id.toIntOrNull() ?: return@flow
        val tracks = loadTracks { chartPage(id, it) }
        emit(RemotePlaylist(chart.id, chart.name, chart.coverUrl, tracks))
    }

    override fun getCharts() = flow {
        // The MV-only chart has video IDs, no playable song IDs.
        emit(QqMusicJson.parseCharts(post("musicToplist.ToplistInfoServer", "GetAll", JSONObject())).filterNot { it.id == "201" })
    }

    // ── 登录（账号密码走 QQ 网页登录页；WebView 抓 Cookie 后 importLogin） ──

    override fun loginAccount(username: String, password: String): Flow<Result<Unit>> = flow {
        emit(Result.failure(IllegalStateException("QQ Music web login required")))
    }

    override fun importLogin(cookie: String, nickname: String) {
        if (!hasLoginCookie(cookie)) return
        this.cookie = cookie
        this.nickname = nickname
        _isLoggedIn.value = hasLoginCookie(cookie)
        onLoginChanged(cookie, nickname, System.currentTimeMillis())
    }

    /** QQ 网页登录只给 cookie（uin）没有昵称；回退显示 QQ 号。 */
    override suspend fun resolveAccountNickname(): String {
        if (nickname.isNotBlank()) return nickname
        return QqMusicJson.uin(cookie).takeIf { it.isNotBlank() && it != "0" } ?: ""
    }

    override fun logout() {
        cookie = ""
        nickname = ""
        _isLoggedIn.value = false
        onLoginChanged("", "", 0L)
    }

    // ── MusicU POST ───────────────────────────────────────

    private suspend fun post(module: String, method: String, param: JSONObject): String =
        withContext(Dispatchers.IO) {
            try {
                val comm = JSONObject()
                    .put("cv", 4747474)
                    .put("ct", 24)
                    .put("format", "json")
                    .put("inCharset", "utf-8")
                    .put("outCharset", "utf-8")
                    .put("notice", 0)
                    .put("platform", "yqq.json")
                    .put("needNewCode", 1)
                    .put("uin", QqMusicJson.uin(cookie).toLongOrNull() ?: 0L)
                val payload = JSONObject()
                    .put("comm", comm)
                    .put("req_0", JSONObject().put("module", module).put("method", method).put("param", param))
                val body = payload.toString()
                val url = "https://u.y.qq.com/cgi-bin/musicu.fcg"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Referer", "https://y.qq.com/")
                    .header("Content-Type", "application/json")
                    .apply { if (cookie.isNotBlank()) header("Cookie", cookie) }
                    .post(body.toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() ?: "" else ""
                }
            } catch (_: Exception) {
                ""
            }
        }

    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    }
}

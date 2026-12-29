package com.asmrhelper.data.music.bilibili

import android.content.Context
import com.asmrhelper.data.music.loadTracks
import com.asmrhelper.data.music.TrackPage
import com.asmrhelper.R
import com.asmrhelper.domain.model.music.RemoteArtist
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * B站视频音频源。把「视频」映射为 [RemoteSong]（title=视频名、artist=上传者、
 * coverUrl=封面、publishTime=发布时间、id=bvid）。搜索/取流走 WBI 签名接口。
 * 登录走 WebView 登录页（扫码 + 账号密码都在网页内），鉴权键 `SESSDATA`。
 */
class BilibiliMusicSource(
    private val client: OkHttpClient,
    private val context: Context,
    persistedCookie: String = "",
    persistedNickname: String = "",
    private val onLoginChanged: (cookie: String, nickname: String, loginTime: Long) -> Unit = { _, _, _ -> }
) : MusicSource {

    private val _diagnostic = MutableStateFlow("")
    val diagnostic = _diagnostic.asStateFlow()
    private val recent = object : LinkedHashMap<String, BiliRoutes>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, BiliRoutes>?) = size > 4
    }
    class Failure(message: String) : IOException(message)

    fun report(stage: Int, detail: String) {
        _diagnostic.value = context.getString(stage) + " · " + detail
    }

    private fun fail(stage: Int, detail: Int, code: String = ""): Nothing {
        val message = context.getString(stage) + " · " + context.getString(detail) +
            if (code.isEmpty()) "" else " ($code)"
        _diagnostic.value = message
        throw Failure(message)
    }

    private fun checkCode(stage: Int, code: Int, http: Boolean = false): Nothing {
        val detail = when (code) {
            412, 429, -352, -412, -509, -799 -> R.string.bili_block
            401, -101, -111 -> R.string.bili_login
            403 -> R.string.bili_api_denied
            -403, -10403 -> R.string.bili_rights
            404, -404, 62002, 62004 -> R.string.bili_missing
            else -> R.string.bili_failed
        }
        fail(stage, detail, if (http) "HTTP $code" else "API $code")
    }

    override val id: String = "bilibili"
    override val displayNameRes: Int = R.string.source_bilibili

    @Volatile private var cookie: String = persistedCookie
    private var nickname: String = persistedNickname

    private val _isLoggedIn = MutableStateFlow(cookie.contains("SESSDATA"))
    override val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    override val supportsAccountLogin: Boolean = false
    override val requiresLogin: Boolean = false
    override val webLogin: WebLoginConfig =
        WebLoginConfig("https://passport.bilibili.com/login", "https://www.bilibili.com", setOf("SESSDATA"))

    /** WBI mixinKey 内存缓存（nav 拉取一次，失败下次重试）。 */
    @Volatile private var cachedMixinKey: String? = null

    /** B站风控指纹 Cookie（服务端下发，持久化复用，避免反复换指纹被风控）。 */
    private val biliPrefs by lazy { context.getSharedPreferences("bili_anti_risk", Context.MODE_PRIVATE) }
    @Volatile private var cachedFingerprint: Map<String, String>? = loadFingerprint()

    override fun search(keyword: String, page: Int): Flow<List<RemoteSong>> = flow {
        val params = mapOf(
            "search_type" to "video",
            "keyword" to keyword,
            "page" to page.toString(),
            "page_size" to "30"
        )
        emit(BilibiliJson.parseSearch(wbiGet("x/web-interface/wbi/search/type", params)))
    }

    /** 搜索博主/UP主（`search_type=bili_user`）。 */
    override fun searchArtists(keyword: String): Flow<List<RemoteArtist>> = flow {
        val params = mapOf(
            "search_type" to "bili_user",
            "keyword" to keyword,
            "page" to "1"
        )
        emit(BilibiliJson.parseUserSearch(wbiGet("x/web-interface/wbi/search/type", params)))
    }

    /** 热门视频（`x/web-interface/popular`）作为「热门」。拉 50 条做池子随机抽 10 条，刷新即随机重新分配。 */
    override fun getRecommendations(): Flow<List<RemoteSong>> = flow {
        val pool = BilibiliJson.parsePopular(get("x/web-interface/popular", "ps=50&pn=1"))
        emit(pool.shuffled().take(10))
    }

    /** 热门视频也挂到排行榜 tab（单一「热门」榜）。 */
    override fun getCharts(): Flow<List<RemoteChart>> = flow {
        val videos = BilibiliJson.parsePopular(get("x/web-interface/popular", "ps=20&pn=1"))
        emit(
            if (videos.isEmpty()) emptyList()
            else listOf(RemoteChart(id = "popular", name = context.getString(R.string.bili_popular), songs = videos))
        )
    }

    private val shortClient by lazy {
        client.newBuilder().followRedirects(false).followSslRedirects(false).build()
    }

    private suspend fun link(input: String): BiliLink {
        BiliLink.parse(input)?.let { return it }
        val short = BiliLink.shareUrl(input)?.takeIf { it.host == "b23.tv" }
            ?: fail(R.string.bili_short, R.string.bili_bad_link)
        return withContext(Dispatchers.IO) {
            val request = Request.Builder().url(short.newBuilder().scheme("https").port(443).build()).build()
            try {
                shortClient.newCall(request).execute().use { response ->
                    if (response.code !in 200..399) checkCode(R.string.bili_short, response.code, true)
                    val dest = response.header("Location")?.let { short.resolve(it) }
                    val parsed = dest?.let { BiliLink.parse(it.toString()) }
                        ?: fail(R.string.bili_short, R.string.bili_bad_link)
                    val page = short.queryParameter("p")?.toIntOrNull()?.takeIf { it > 0 }
                    if (page != null && dest.queryParameter("p") == null) parsed.copy(page = page) else parsed
                }
            } catch (e: Failure) { throw e }
            catch (_: IOException) { fail(R.string.bili_short, R.string.bili_net) }
        }
    }

    suspend fun video(input: String): BiliVideo {
        val link = link(input)
        val json = signed("x/web-interface/wbi/view", mapOf("bvid" to link.id), R.string.bili_meta)
        return link.video(json) ?: fail(R.string.bili_meta, R.string.video_extract_bili_no_part)
    }

    suspend fun streams(video: BiliVideo, audioOnly: Boolean): List<String> {
        val params = mapOf("bvid" to video.id, "cid" to video.selected.cid.toString(),
            "fnval" to "16", "fnver" to "0", "fourk" to "0", "otype" to "json", "platform" to "pc")
        val json = signed("x/player/wbi/playurl", params, R.string.bili_audio)
        val urls = BilibiliJson.streamUrls(json, audioOnly)
        if (urls.isEmpty()) fail(R.string.bili_audio, R.string.video_extract_no_audio_stream)
        if (audioOnly) report(R.string.bili_audio, context.getString(R.string.bili_ready, urls.size))
        return urls
    }

    suspend fun resolve(input: String, failed: String? = null): String {
        // Never use a cached, expiring URL on a new play.
        val previous = synchronized(recent) { recent[input] }
        val routes = if (failed == null) BiliRoutes(streams(video(input), audioOnly = false))
        else (previous ?: BiliRoutes(emptyList())).afterFailure(failed) {
            streams(video(input), audioOnly = false)
        }
        synchronized(recent) { recent[input] = routes }
        val next = routes.next ?: run {
            val previousError = _diagnostic.value
            val message = context.getString(R.string.bili_exhausted)
            _diagnostic.value = if (previousError.isBlank()) message else "$previousError · $message"
            throw Failure(message)
        }
        if (failed == null) report(R.string.bili_audio, context.getString(R.string.bili_ready, routes.urls.size))
        return next
    }

    override fun getSongUrl(songId: String, quality: String): Flow<String> = flow {
        val url = try { resolve(songId) } catch (_: Failure) { "" }
        emit(url)
    }

    override fun getLyric(songId: String): Flow<RemoteLyric> = flowOf(RemoteLyric())

    override fun getCoverUrl(songId: String): Flow<String> = flow {
        emit(BilibiliJson.parseView(wbiGet("x/web-interface/wbi/view", mapOf("bvid" to songId)))?.coverUrl ?: "")
    }

    override fun getSongDetail(songId: String): Flow<RemoteSong> = flow {
        BilibiliJson.parseView(wbiGet("x/web-interface/wbi/view", mapOf("bvid" to songId)))?.let { emit(it) }
    }

    override fun getPlaylist(playlistId: String): Flow<RemotePlaylist> = flow {
        // 收藏夹（media_id）内视频；普通歌单/榜单无此概念，返回空。
        // 收藏夹接口已强制要求 WBI 签名，否则返回 -352 风控、打不开。
        val songs = loadTracks { page ->
            val result = wbiGet("x/v3/fav/resource/list", mapOf(
                "media_id" to playlistId, "pn" to page.toString(), "ps" to "20"))
            val data = result.optJSONObject("data")
            val count = data?.optJSONArray("medias")?.length() ?: 0
            TrackPage(BilibiliJson.parseFavMedia(result), data?.optBoolean("has_more",count>=20) == true)
        }
        emit(RemotePlaylist(playlistId, "", songs = songs))
    }

    /** 当前登录用户收藏夹列表（需登录）；匿名/失败返回空。 */
    override fun getUserPlaylists(): Flow<List<RemotePlaylist>> = flow {
        val mid = resolveUid()
        if (mid <= 0) {
            emit(emptyList())
            return@flow
        }
        // 收藏夹列表接口同样需要 WBI 签名，否则返回 -352 风控、列表为空。
        emit(BilibiliJson.parseFavFolders(wbiGet("x/v3/fav/folder/created/list-all", mapOf("up_mid" to mid.toString()))))
    }

    /** 动态（feed）视频（需登录）；匿名/失败返回空。最多展示 25 条。 */
    override fun getRadio(): Flow<List<RemoteSong>> = flow {
        emit(BilibiliJson.parseDynamicFeed(get("x/polymer/web-dynamic/v1/feed/all", "type=video&page=1")).take(25))
    }

    /** 每日推荐：B站无对应匿名接口，复用热门视频作为兜底。 */
    override fun getDailyRecommendSongs(): Flow<List<RemoteSong>> = flow {
        emit(BilibiliJson.parsePopular(get("x/web-interface/popular", "ps=20&pn=1")))
    }

    /** UP主（博主）的视频列表：空间视频 `x/space/wbi/arc/search`。 */
    override fun getArtistSongs(artistId: String): Flow<List<RemoteSong>> = flow {
        emit(loadTracks { page ->
            val params = mapOf("mid" to artistId, "ps" to "30", "pn" to page.toString(), "order" to "pubdate")
            val result = wbiGet("x/space/wbi/arc/search", params)
            val tracks = BilibiliJson.parseSpaceVideos(result)
            val count = result.optJSONObject("data")?.optJSONObject("page")?.optInt("count",-1) ?: -1
            TrackPage(tracks, if (count>=0) page*30<count else tracks.size>=30)
        })
    }

    // ── 登录 ───────────────────────────────────────────

    override fun loginAccount(username: String, password: String): Flow<Result<Unit>> = flow {
        emit(Result.failure(IllegalStateException(context.getString(R.string.login_bili_use_web))))
    }

    override fun importLogin(cookie: String, nickname: String) {
        clearSessionCache()
        this.cookie = cookie
        this.nickname = nickname
        _isLoggedIn.value = cookie.contains("SESSDATA")
        onLoginChanged(cookie, nickname, System.currentTimeMillis())
    }

    /** 网页登录无昵称：nav 返回 `data.uname` 按需拉取。 */
    override suspend fun resolveAccountNickname(): String {
        if (nickname.isNotBlank()) return nickname
        val n = BilibiliJson.parseNickname(get("x/web-interface/nav", ""))
        if (n.isBlank()) return ""
        nickname = n
        onLoginChanged(cookie, n, System.currentTimeMillis())
        return n
    }

    override fun logout() {
        clearSessionCache()
        cookie = ""
        nickname = ""
        _isLoggedIn.value = false
        onLoginChanged("", "", 0L)
    }

    // ── HTTP ───────────────────────────────────────────

    private fun clearSessionCache() {
        synchronized(recent) { recent.clear() }
        cachedMixinKey = null
        _diagnostic.value = ""
    }

    private suspend fun wbiGet(path: String, params: Map<String, String>): JSONObject =
        try { signed(path, params, R.string.bili_session) } catch (_: Failure) { JSONObject() }

    private suspend fun signed(path: String, params: Map<String, String>, stage: Int): JSONObject {
        val key = cachedMixinKey ?: run {
            val nav = request("x/web-interface/nav", "", R.string.bili_session)
            val keys = BilibiliJson.parseWbiKeys(nav)
                ?: fail(R.string.bili_session, R.string.bili_bad_data)
            BilibiliWbi.mixinKey(keys.first, keys.second).also { cachedMixinKey = it }
        }
        return request(path, BilibiliWbi.sign(key, params), stage)
    }

    private suspend fun get(path: String, query: String): JSONObject =
        try { request(path, query, R.string.bili_session) } catch (_: Failure) { JSONObject() }

    private suspend fun request(path: String, query: String, stage: Int): JSONObject = withContext(Dispatchers.IO) {
        try {
            val url = if (query.isBlank()) "$BASE/$path" else "$BASE/$path?$query"
            val builder = Request.Builder().url(url)
                .header("User-Agent", BilibiliFingerprint.WEB_UA)
                .header("Referer", "https://www.bilibili.com/")
            val ck = buildCookie()
            if (ck.isNotBlank()) builder.header("Cookie", ck)
            currentCoroutineContext().ensureActive()
            client.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) checkCode(stage, resp.code, true)
                val json = JSONObject(resp.body?.string().orEmpty())
                if (!json.has("code")) fail(stage, R.string.bili_bad_data)
                val code = json.optInt("code", -1)
                // Anonymous nav still supplies public session metadata.
                if (code != 0 && !(path == "x/web-interface/nav" && code == -101 && !isLoggedIn.value)) {
                    cachedMixinKey = null
                    checkCode(stage, code)
                }
                json
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Failure) { throw e }
        catch (_: IOException) { fail(stage, R.string.bili_net) }
        catch (_: Exception) { fail(stage, R.string.bili_bad_data) }
    }

    /** 当前登录用户 UID（nav `data.mid`），未登录返回 0。 */
    private suspend fun resolveUid(): Long =
        BilibiliJson.parseUid(get("x/web-interface/nav", ""))

    /** Cookie：风控指纹 + 登录 SESSDATA。 */
    private fun buildCookie(): String {
        val bili = fingerprintCookie()
        val login = cookie.trim()
        return when {
            bili.isBlank() -> login
            login.isBlank() -> bili
            else -> "$bili; $login"
        }
    }

    /** 返回 B站风控指纹 Cookie 头（缓存优先，为空才走 finger/spi 拉取）。 */
    private fun fingerprintCookie(): String {
        val fp = cachedFingerprint ?: fetchAndCacheFingerprint()
        return if (fp.isNullOrEmpty()) "" else BilibiliFingerprint.toCookieHeader(fp)
    }

    private fun loadFingerprint(): Map<String, String>? {
        val fp = linkedMapOf<String, String>()
        for (k in BilibiliFingerprint.FINGERPRINT_KEYS) {
            val v = biliPrefs.getString(k, null)
            if (v.isNullOrBlank()) return null
            fp[k] = v
        }
        // 注意：服务端下发的真实 buvid3 本身就以 "infoc" 结尾（如 `72E4...infoc`），
        // 不能再按结尾 "infoc" 判定为「旧版本地假指纹」，否则每次启动都会误删真指纹、
        // 反复换指纹反而触发风控。缺字段才返回 null 触发重取。
        return fp
    }

    private fun fetchAndCacheFingerprint(): Map<String, String> {
        val fetched = BilibiliFingerprint.fetch()
        if (fetched.isNotEmpty()) {
            cachedFingerprint = fetched
            val editor = biliPrefs.edit()
            fetched.forEach { (k, v) -> editor.putString(k, v) }
            editor.apply()
        }
        return fetched
    }

    companion object {
        private const val BASE = "https://api.bilibili.com"
    }
}

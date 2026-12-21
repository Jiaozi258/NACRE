package com.asmrhelper.domain.music

import androidx.annotation.StringRes
import com.asmrhelper.domain.model.music.RemoteAlbum
import com.asmrhelper.domain.model.music.RemoteArtist
import com.asmrhelper.domain.model.music.RemoteChart
import com.asmrhelper.domain.model.music.RemoteLyric
import com.asmrhelper.domain.model.music.RemotePlaylist
import com.asmrhelper.domain.model.music.RemoteSong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first

/**
 * 音乐音源统一接口。由各平台的原生实现（如 `NeteaseMusicSource`）直接请求
 * 官方接口（weapi 加密等）并归一化为这些方法。
 */
/** WebView 网页登录配置：登录页 URL、抓 Cookie 的域、判定登录态的鉴权键。
 *  [userAgent] 为 null 时用移动端 UA；桌面登录页（如 y.qq.com 需桌面 UA 才渲染「登录」按钮）
 *  显式传入桌面 UA。[hintRes] 为加载完成后的操作提示（null 用通用提示）。 */
data class WebLoginConfig(
    val url: String,
    val cookieDomain: String,
    val cookieKeys: Set<String>,
    val userAgent: String? = null,
    val hintRes: Int? = null,
    // 同登录凭据一起保存，但这些键单独出现时不能判定为已登录。
    val companionKeys: Set<String> = emptySet()
)

data class SongPage(val rows: List<RemoteSong>, val next: String?)

interface MusicSource {
    val id: String
    @get:StringRes val displayNameRes: Int
    val isLoggedIn: StateFlow<Boolean>

    suspend fun checkConnection(): Boolean = isLoggedIn.value && getRecommendations().first().isNotEmpty()

    /** 网页登录（WebView 抓 Cookie）配置；null 表示该源不支持网页登录。 */
    val webLogin: WebLoginConfig?
        get() = null

    /** 是否支持账号密码 API 登录（否则仅提供网页登录）。 */
    val supportsAccountLogin: Boolean
        get() = false

    /** 未登录是否允许切换到该源浏览（B站/YouTube 可匿名搜索/热门，网易云/QQ 需登录）。 */
    val requiresLogin: Boolean
        get() = true

    fun search(keyword: String, page: Int): Flow<List<RemoteSong>>

    suspend fun songPage(keyword: String, cursor: String?): SongPage {
        val page = cursor?.toIntOrNull() ?: 1
        val rows = search(keyword,page).first()
        return SongPage(rows,if (rows.isEmpty()) null else (page+1).toString())
    }

    /** 搜索歌手；不支持时返回空。 */
    fun searchArtists(keyword: String): Flow<List<RemoteArtist>> = flowOf(emptyList())

    /** 搜索歌单；不支持时返回空。 */
    fun searchPlaylists(keyword: String): Flow<List<RemotePlaylist>> = flowOf(emptyList())

    /** 搜索专辑；不支持时返回空。 */
    fun searchAlbums(keyword: String): Flow<List<RemoteAlbum>> = flowOf(emptyList())

    /** 歌手的歌曲列表（热门歌曲）；不支持时返回空。 */
    fun getArtistSongs(artistId: String): Flow<List<RemoteSong>> = flowOf(emptyList())

    /** 专辑歌曲列表；不支持时返回空。 */
    fun getAlbumSongs(albumId: String): Flow<List<RemoteSong>> = flowOf(emptyList())

    suspend fun albumInfo(albumId: String): com.asmrhelper.domain.model.music.AlbumInfo? = null
    suspend fun musicVideo(songId: String): String? = null

    fun getSongUrl(songId: String, quality: String = "standard"): Flow<String>
    fun getLyric(songId: String): Flow<RemoteLyric>
    fun getCoverUrl(songId: String): Flow<String>
    fun getSongDetail(songId: String): Flow<RemoteSong>
    fun getPlaylist(playlistId: String): Flow<RemotePlaylist>
    fun getRecommendations(): Flow<List<RemoteSong>>
    fun getCharts(): Flow<List<RemoteChart>>
    fun getChartDetail(chart: RemoteChart): Flow<RemotePlaylist> = getPlaylist(chart.id)

    /** 当前登录用户的歌单列表（需登录）；未登录或不支持时返回空。 */
    fun getUserPlaylists(): Flow<List<RemotePlaylist>> = flowOf(emptyList())

    /** 电台（私人 FM / 推荐电台）歌曲；未登录或不支持时返回空。 */
    fun getRadio(): Flow<List<RemoteSong>> = flowOf(emptyList())

    /** 每日推荐歌曲（需登录）；未登录或不支持时返回空。 */
    fun getDailyRecommendSongs(): Flow<List<RemoteSong>> = flowOf(emptyList())

    /** 推荐歌单（探索模块「歌单推荐」）；不支持时返回空。 */
    fun getRecommendPlaylists(): Flow<List<RemotePlaylist>> = flowOf(emptyList())

    /** 每日播客（探索模块，电台节目归一化为可播歌曲）；不支持时返回空。 */
    fun getDailyPodcasts(): Flow<List<RemoteSong>> = flowOf(emptyList())

    /** 搜索电台/播客；不支持时返回空。 */
    fun searchPodcasts(keyword: String): Flow<List<RemotePlaylist>> = flowOf(emptyList())

    /** 电台的节目列表（播客详情）；不支持时返回空。 */
    fun getDjPrograms(radioId: String): Flow<List<RemoteSong>> = flowOf(emptyList())

    fun loginAccount(username: String, password: String): Flow<Result<Unit>>
    fun importLogin(cookie: String, nickname: String)
    fun logout()

    /** 解析当前登录用户的昵称（网页/扫码登录时昵称为空，按需拉取）；返回空表示无法解析。 */
    suspend fun resolveAccountNickname(): String = ""
}

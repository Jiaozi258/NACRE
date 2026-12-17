package com.asmrhelper.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.asmrhelper.R
import com.asmrhelper.data.local.db.entity.PlayHistoryEntity
import com.asmrhelper.data.music.MusicSourceManager
import com.asmrhelper.data.repository.PlayHistoryRepositoryImpl
import com.asmrhelper.domain.model.Audio
import com.asmrhelper.domain.model.music.RemoteAlbum
import com.asmrhelper.domain.model.music.RemoteArtist
import com.asmrhelper.domain.model.music.RemoteChart
import com.asmrhelper.domain.model.music.RemotePlaylist
import com.asmrhelper.domain.model.music.RemoteSong
import com.asmrhelper.domain.music.MusicSource
import com.asmrhelper.domain.music.SourceConfig
import com.asmrhelper.domain.repository.SettingsRepository
import com.asmrhelper.player.PlayerEvent
import com.asmrhelper.player.PlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import javax.inject.Inject

/**
 * 发现页状态机：搜索 / 推荐 / 排行榜 / 最近播放，以及在线流播放。
 * 活动音源由原生平台实现，恒可用。
 */
@HiltViewModel
class DiscoverViewModel @Inject constructor(
    private val musicSourceManager: MusicSourceManager,
    private val playHistoryRepository: PlayHistoryRepositoryImpl,
    private val playerManager: PlayerManager,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    /** 活动音源：原生源恒可用。 */
    val activeSource: StateFlow<MusicSource> = musicSourceManager.activeSource

    /** 平台列表 + 当前活动平台（用于发现页「换平台」入口）。 */
    val musicSources: StateFlow<List<SourceConfig>> = musicSourceManager.sources
    val activeSourceId: StateFlow<String> = musicSourceManager.activeSourceId

    fun sourceFor(config: SourceConfig): MusicSource = musicSourceManager.sourceFor(config)

    fun setActiveSource(id: String) {
        viewModelScope.launch { musicSourceManager.setActive(id) }
    }

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching.asStateFlow()

    private val _searchResults = MutableStateFlow<List<RemoteSong>>(emptyList())
    val searchResults: StateFlow<List<RemoteSong>> = _searchResults.asStateFlow()

    private val _artistResults = MutableStateFlow<List<RemoteArtist>>(emptyList())
    val artistResults: StateFlow<List<RemoteArtist>> = _artistResults.asStateFlow()

    private val _playlistResults = MutableStateFlow<List<RemotePlaylist>>(emptyList())
    val playlistResults: StateFlow<List<RemotePlaylist>> = _playlistResults.asStateFlow()

    private val _albumResults = MutableStateFlow<List<RemoteAlbum>>(emptyList())
    val albumResults: StateFlow<List<RemoteAlbum>> = _albumResults.asStateFlow()

    /** 播客（电台）搜索结果。 */
    private val _podcastResults = MutableStateFlow<List<RemotePlaylist>>(emptyList())
    val podcastResults: StateFlow<List<RemotePlaylist>> = _podcastResults.asStateFlow()

    /** 搜索类型标签：0=歌曲，1=歌手，2=歌单，3=专辑，4=播客。 */
    private val _searchTab = MutableStateFlow(0)
    val searchTab: StateFlow<Int> = _searchTab.asStateFlow()

    /** 点开的歌手详情及其歌曲。 */
    private val _artistDetail = MutableStateFlow<RemoteArtist?>(null)
    val artistDetail: StateFlow<RemoteArtist?> = _artistDetail.asStateFlow()

    private val _artistDetailSongs = MutableStateFlow<List<RemoteSong>>(emptyList())
    val artistDetailSongs: StateFlow<List<RemoteSong>> = _artistDetailSongs.asStateFlow()

    /** 点开的歌单详情及其歌曲。 */
    private val _playlistDetail = MutableStateFlow<RemotePlaylist?>(null)
    val playlistDetail: StateFlow<RemotePlaylist?> = _playlistDetail.asStateFlow()

    private val _playlistDetailSongs = MutableStateFlow<List<RemoteSong>>(emptyList())
    val playlistDetailSongs: StateFlow<List<RemoteSong>> = _playlistDetailSongs.asStateFlow()

    /** 点开的专辑详情及其歌曲。 */
    private val _albumDetail = MutableStateFlow<RemoteAlbum?>(null)
    val albumDetail: StateFlow<RemoteAlbum?> = _albumDetail.asStateFlow()

    private val _albumDetailSongs = MutableStateFlow<List<RemoteSong>>(emptyList())
    val albumDetailSongs: StateFlow<List<RemoteSong>> = _albumDetailSongs.asStateFlow()

    /** 点开的播客（电台）详情及其节目列表。 */
    private val _podcastDetail = MutableStateFlow<RemotePlaylist?>(null)
    val podcastDetail: StateFlow<RemotePlaylist?> = _podcastDetail.asStateFlow()

    private val _podcastPrograms = MutableStateFlow<List<RemoteSong>>(emptyList())
    val podcastPrograms: StateFlow<List<RemoteSong>> = _podcastPrograms.asStateFlow()

    /** 初始/刷新加载中：发现页首次进入或重试时显示加载态。 */
    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    /** 加载失败（公共模块推荐/榜单均为空，大概率断网）；失败时各标签显示重试按钮。 */
    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed.asStateFlow()

    private val _recommendations = MutableStateFlow<List<RemoteSong>>(emptyList())
    val recommendations: StateFlow<List<RemoteSong>> = _recommendations.asStateFlow()

    private val _charts = MutableStateFlow<List<RemoteChart>>(emptyList())
    val charts: StateFlow<List<RemoteChart>> = _charts.asStateFlow()

    /** 每日推荐歌曲（需登录）。 */
    private val _dailyRecommend = MutableStateFlow<List<RemoteSong>>(emptyList())
    val dailyRecommend: StateFlow<List<RemoteSong>> = _dailyRecommend.asStateFlow()

    /** 电台（私人 FM）歌曲（需登录）。 */
    private val _radio = MutableStateFlow<List<RemoteSong>>(emptyList())
    val radio: StateFlow<List<RemoteSong>> = _radio.asStateFlow()

    /** 用户歌单（需登录）。 */
    private val _userPlaylists = MutableStateFlow<List<RemotePlaylist>>(emptyList())
    val userPlaylists: StateFlow<List<RemotePlaylist>> = _userPlaylists.asStateFlow()

    /** 推荐歌单（探索模块「歌单推荐」，每天取前 5 个）。 */
    private val _recommendPlaylists = MutableStateFlow<List<RemotePlaylist>>(emptyList())
    val recommendPlaylists: StateFlow<List<RemotePlaylist>> = _recommendPlaylists.asStateFlow()

    /** 每日播客（探索模块，每天取前 5 个）。 */
    private val _dailyPodcasts = MutableStateFlow<List<RemoteSong>>(emptyList())
    val dailyPodcasts: StateFlow<List<RemoteSong>> = _dailyPodcasts.asStateFlow()

    /** 当前展开的歌单 id 及其已拉取的歌曲。 */
    private val _expandedPlaylistId = MutableStateFlow<String?>(null)
    val expandedPlaylistId: StateFlow<String?> = _expandedPlaylistId.asStateFlow()

    private val _expandedPlaylistSongs = MutableStateFlow<List<RemoteSong>>(emptyList())
    val expandedPlaylistSongs: StateFlow<List<RemoteSong>> = _expandedPlaylistSongs.asStateFlow()

    private var detailJob: Job? = null
    private val _detailLoading = MutableStateFlow(false)
    val detailLoading = _detailLoading.asStateFlow()
    private var detailChart: RemoteChart? = null

    /** 最近播放：复用本地播放历史（这些是本地文件，播放时直接用 filePath）。 */
    val recent: StateFlow<List<PlayHistoryEntity>> = playHistoryRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 一次性消息（如「无法获取播放地址」），UI 消费后清空。 */
    private val _messageRes = MutableStateFlow<Int?>(null)
    val messageRes: StateFlow<Int?> = _messageRes.asStateFlow()

    /** 正在获取播放链接的歌曲 id（非空时 UI 显示「正在获取歌曲链接」加载态）。 */
    private val _fetchingSongId = MutableStateFlow<String?>(null)
    val fetchingSongId: StateFlow<String?> = _fetchingSongId.asStateFlow()

    /** 「发现页设置」中被隐藏的模块 id（默认全显示）。 */
    val hiddenModules: StateFlow<Set<String>> = settingsRepository.getDiscoverHiddenModules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private var refreshJob: Job? = null

    init {
        // 初始拉取 + 音源切换 / 登录状态变化时刷新（登录后能立刻看到歌单/电台/每日推荐）。
        viewModelScope.launch {
            activeSource.flatMapLatest { it.isLoggedIn }.collect {
                closePlaylist()
                _charts.value = emptyList()
                _userPlaylists.value = emptyList()
                refresh()
            }
        }
    }

    /** 重新拉取推荐 + 排行榜 + 电台 + 用户歌单（音源切换/登录后调用）。 */
    fun refresh() {
        refreshJob?.cancel()
        _loading.value = true
        _loadFailed.value = false
        refreshJob = viewModelScope.launch {
            val source = activeSource.value
            coroutineScope {
                launch { source.getRecommendations().collect { _recommendations.value = it } }
                launch { source.getCharts().collect { _charts.value = it } }
                launch { source.getDailyRecommendSongs().collect { _dailyRecommend.value = it } }
                launch { source.getRadio().collect { _radio.value = it } }
                launch { source.getUserPlaylists().collect { _userPlaylists.value = it } }
                launch { source.getRecommendPlaylists().collect { _recommendPlaylists.value = it.take(5) } }
                launch { source.getDailyPodcasts().collect { _dailyPodcasts.value = it.take(5) } }
            }
            _loading.value = false
            // 推荐 + 排行榜为免登录公共模块：两者都为空即视为加载失败（大概率断网），
            // 避免各标签静默显示「暂无内容」而被误认为模块被关闭。
            if (_recommendations.value.isEmpty() && _charts.value.isEmpty()) {
                _loadFailed.value = true
            }
        }
    }

    fun onQueryChange(value: String) {
        _query.value = value
        if (value.isBlank()) {
            _searchResults.value = emptyList()
            _artistResults.value = emptyList()
            _playlistResults.value = emptyList()
            _albumResults.value = emptyList()
            _podcastResults.value = emptyList()
            _searching.value = false
            _searchTab.value = 0
            _artistDetail.value = null
            _artistDetailSongs.value = emptyList()
            closePlaylist()
            _albumDetail.value = null
            _albumDetailSongs.value = emptyList()
            _podcastDetail.value = null
            _podcastPrograms.value = emptyList()
            return
        }
        search(value)
    }

    fun search(query: String) {
        val source = activeSource.value
        _searching.value = true
        viewModelScope.launch {
            coroutineScope {
                launch { source.search(query, 1).collect { list -> _searchResults.value = list } }
                launch { source.searchArtists(query).collect { list -> _artistResults.value = list } }
                launch { source.searchPlaylists(query).collect { list -> _playlistResults.value = list } }
                launch { source.searchAlbums(query).collect { list -> _albumResults.value = list } }
                launch { source.searchPodcasts(query).collect { list -> _podcastResults.value = list } }
            }
            _searching.value = false
        }
    }

    fun setSearchTab(tab: Int) {
        _searchTab.value = tab
    }

    /** 点开搜索结果中的歌手：拉取其歌曲并进入详情。 */
    fun openArtist(artist: RemoteArtist) {
        _artistDetail.value = artist
        _artistDetailSongs.value = emptyList()
        val source = activeSource.value
        viewModelScope.launch {
            source.getArtistSongs(artist.id).collect { songs -> _artistDetailSongs.value = songs }
        }
    }

    fun closeArtist() {
        _artistDetail.value = null
        _artistDetailSongs.value = emptyList()
    }

    fun openChart(chart: RemoteChart) {
        loadDetail(RemotePlaylist(chart.id, chart.name, chart.coverUrl, chart.songs), chart)
    }

    fun openPlaylist(playlist: RemotePlaylist) = loadDetail(playlist, null)

    fun retryDetail() {
        _playlistDetail.value?.let { loadDetail(it, detailChart) }
    }

    private fun loadDetail(playlist: RemotePlaylist, chart: RemoteChart?) {
        detailJob?.cancel()
        detailChart = chart
        _playlistDetail.value = playlist
        _playlistDetailSongs.value = playlist.songs
        _detailLoading.value = true
        val source = activeSource.value
        detailJob = viewModelScope.launch {
            try {
                val result = if (chart == null) source.getPlaylist(playlist.id)
                    else source.getChartDetail(chart)
                result.collect { detail ->
                    if (detail.songs.isNotEmpty()) _playlistDetailSongs.value = detail.songs
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep any preview tracks already supplied by the source.
            } finally {
                if (kotlinx.coroutines.currentCoroutineContext()[Job]?.isActive == true) {
                    _detailLoading.value = false
                }
            }
        }
    }

    fun closePlaylist() {
        detailJob?.cancel()
        detailChart = null
        _detailLoading.value = false
        _playlistDetail.value = null
        _playlistDetailSongs.value = emptyList()
    }

    fun openAlbum(album: RemoteAlbum) {
        _albumDetail.value = album
        _albumDetailSongs.value = album.songs
        val source = activeSource.value
        viewModelScope.launch {
            source.getAlbumSongs(album.id).collect { songs ->
                if (songs.isNotEmpty()) _albumDetailSongs.value = songs
            }
        }
    }

    fun closeAlbum() {
        _albumDetail.value = null
        _albumDetailSongs.value = emptyList()
    }

    /** 点开搜索结果中的播客（电台）：拉取其节目列表并进入详情。 */
    fun openPodcast(podcast: RemotePlaylist) {
        _podcastDetail.value = podcast
        _podcastPrograms.value = emptyList()
        val source = activeSource.value
        viewModelScope.launch {
            source.getDjPrograms(podcast.id).collect { programs -> _podcastPrograms.value = programs }
        }
    }

    fun closePodcast() {
        _podcastDetail.value = null
        _podcastPrograms.value = emptyList()
    }

    fun loadRecommendations() {
        val source = activeSource.value
        viewModelScope.launch {
            source.getRecommendations().collect { list ->
                _recommendations.value = list
            }
        }
    }

    fun loadCharts() {
        val source = activeSource.value
        viewModelScope.launch {
            source.getCharts().collect { list ->
                _charts.value = list
            }
        }
    }

    fun loadDailyRecommend() {
        val source = activeSource.value
        viewModelScope.launch {
            source.getDailyRecommendSongs().collect { list ->
                _dailyRecommend.value = list
            }
        }
    }

    fun loadRadio() {
        val source = activeSource.value
        viewModelScope.launch {
            source.getRadio().collect { list ->
                _radio.value = list
            }
        }
    }

    fun loadUserPlaylists() {
        val source = activeSource.value
        viewModelScope.launch {
            source.getUserPlaylists().collect { list ->
                _userPlaylists.value = list
            }
        }
    }

    /** 点击用户歌单：展开并拉取其歌曲，再点收起。 */
    fun toggleUserPlaylist(playlist: RemotePlaylist) {
        if (_expandedPlaylistId.value == playlist.id) {
            _expandedPlaylistId.value = null
            _expandedPlaylistSongs.value = emptyList()
            return
        }
        _expandedPlaylistId.value = playlist.id
        _expandedPlaylistSongs.value = playlist.songs
        val source = activeSource.value
        viewModelScope.launch {
            source.getPlaylist(playlist.id).collect { detail ->
                if (detail.songs.isNotEmpty()) _expandedPlaylistSongs.value = detail.songs
            }
        }
    }

    /** 切换发现页模块的显示/隐藏。 */
    fun toggleModule(module: String) {
        viewModelScope.launch {
            settingsRepository.setDiscoverModuleHidden(module, module !in hiddenModules.value)
        }
    }

    /** 播放在线歌曲：当前可见列表整段成为播放队列（上限 50 首），点的那首立即播。
     *  所有流地址并发解析，失败/空串的曲目从队列剔除；点的那首失败则提示。
     *  （Review Focus #3：不把空串塞给 ExoPlayer） */
    fun playSongs(songs: List<RemoteSong>, index: Int) {
        if (index !in songs.indices) return
        val source = activeSource.value
        _fetchingSongId.value = songs[index].id
        viewModelScope.launch {
            try {
                val quality = settingsRepository.getPlaybackQuality().first()
                // 上限 50 首，且保证点的那首一定在队列里
                val head = if (index < 50) songs.take(50) else listOf(songs[index])
                val resolved = head.map { song ->
                    async {
                        val url = runCatching { source.getSongUrl(song.id, quality).first() }.getOrDefault("")
                        if (url.isBlank()) null else song.toAudio(url)
                    }
                }.awaitAll()
                val tappedIndex = if (index < 50) index else 0
                val tapped = resolved[tappedIndex]
                if (tapped == null) {
                    _messageRes.value = R.string.discover_play_failed
                } else {
                    playerManager.handleEvent(PlayerEvent.Play(tapped, resolved.filterNotNull()))
                }
            } finally {
                _fetchingSongId.value = null
            }
        }
    }

    /** 播放电台（私人FM）：初始一批歌成为队列，播到末尾自动拉新一批续播，而非循环固定几首。 */
    fun playRadio(songs: List<RemoteSong>) {
        if (songs.isEmpty()) return
        val source = activeSource.value
        _fetchingSongId.value = songs.first().id
        viewModelScope.launch {
            try {
                val quality = settingsRepository.getPlaybackQuality().first()
                val resolved = songs.map { song ->
                    async {
                        val url = runCatching { source.getSongUrl(song.id, quality).first() }.getOrDefault("")
                        if (url.isBlank()) null else song.toAudio(url)
                    }
                }.awaitAll().filterNotNull()
                if (resolved.isEmpty()) {
                    _messageRes.value = R.string.discover_play_failed
                    return@launch
                }
                // 续播回调：每次再拉一批电台歌并解析出流地址
                playerManager.setRadioRefiller {
                    source.getRadio().first().mapNotNull { song ->
                        runCatching {
                            val url = source.getSongUrl(song.id, quality).first()
                            if (url.isBlank()) null else song.toAudio(url)
                        }.getOrNull()
                    }
                }
                playerManager.handleEvent(PlayerEvent.PlayRadio(resolved.first(), resolved))
            } finally {
                _fetchingSongId.value = null
            }
        }
    }

    /** 播放最近播放里的本地文件：整段最近列表成为队列。 */
    fun playRecent(entries: List<PlayHistoryEntity>, index: Int) {
        if (index !in entries.indices) return
        val audios = entries.map { it.toAudio() }
        playerManager.handleEvent(PlayerEvent.Play(audios[index], audios))
    }

    fun consumeMessage() {
        _messageRes.value = null
    }
}

/** 发现页模块 id（用于「发现页设置」的显示开关）。 */
object DiscoverModule {
    const val RECOMMEND = "recommend"   // 热门推荐
    const val DAILY = "daily"           // 每日推荐
    const val RADIO = "radio"           // 电台
    const val CHARTS = "charts"         // 排行榜
    const val PLAYLISTS = "playlists"   // 我的歌单
    const val RECENT = "recent"         // 最近播放
    val ALL = listOf(RECOMMEND, DAILY, RADIO, CHARTS, PLAYLISTS, RECENT)
}

private fun PlayHistoryEntity.toAudio(): Audio = Audio(
    id = id,
    title = audioTitle,
    artist = audioArtist,
    filePath = filePath,
    durationMs = durationMs
)

/** 在线歌曲 → 本地播放模型；流 URL 作为 filePath 交给 ExoPlayer 的 MediaItem.fromUri。 */
fun RemoteSong.toAudio(streamUrl: String): Audio = Audio(
    id = id.toLongOrNull() ?: 0L,
    title = title,
    artist = artist,
    filePath = streamUrl,
    durationMs = durationMs,
    coverUrl = coverUrl,
    sourceId = sourceId,
    sourceSongId = id,
    album = album,
    publishTime = publishTime
)

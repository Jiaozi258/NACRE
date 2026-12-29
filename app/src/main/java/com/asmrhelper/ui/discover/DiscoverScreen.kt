package com.asmrhelper.ui.discover

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.material3.MaterialTheme
import com.asmrhelper.ui.components.MusicPearl as PearlIcon
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.layout.*
import com.asmrhelper.ui.theme.*
import com.asmrhelper.ui.components.AppAlertDialog as AlertDialog
import com.asmrhelper.ui.components.AppField as OutlinedTextField
import com.asmrhelper.ui.components.AppSwitch as Switch
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import com.asmrhelper.ui.theme.appleClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import com.asmrhelper.ui.components.MotionIcon as Icon
import com.asmrhelper.ui.components.MotionButton as IconButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.asmrhelper.R
import com.asmrhelper.data.local.db.entity.PlayHistoryEntity
import com.asmrhelper.domain.model.music.RemoteAlbum
import com.asmrhelper.domain.model.music.RemoteArtist
import com.asmrhelper.domain.model.music.RemoteChart
import com.asmrhelper.domain.model.music.RemotePlaylist
import com.asmrhelper.domain.model.music.RemoteSong
import com.asmrhelper.domain.music.MusicSource
import com.asmrhelper.domain.music.SourceConfig
import com.asmrhelper.ui.theme.DarkBackground
import com.asmrhelper.ui.theme.DarkSurface
import com.asmrhelper.ui.theme.DarkSurfaceVariant
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.SuccessGreen
import com.asmrhelper.ui.theme.TextHint
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary

/** 发现页：搜索 + 四个标签页（推荐/每日/排行榜/歌单）+ 模块显示自定义。 */
@Composable
fun DiscoverScreen(
    modifier: Modifier = Modifier,
    onPlayRequested: () -> Unit = {},
    pageActive: Boolean = true,
    searchRequest: Pair<Long, String>? = null,
    onSearchConsumed: () -> Unit = {},
    viewModel: DiscoverViewModel = hiltViewModel()
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val searching by viewModel.searching.collectAsStateWithLifecycle()
    val nextCursor by viewModel.nextCursor.collectAsStateWithLifecycle()
    val appending by viewModel.appending.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val artistResults by viewModel.artistResults.collectAsStateWithLifecycle()
    val playlistResults by viewModel.playlistResults.collectAsStateWithLifecycle()
    val albumResults by viewModel.albumResults.collectAsStateWithLifecycle()
    val searchTab by viewModel.searchTab.collectAsStateWithLifecycle()
    val artistDetail by viewModel.artistDetail.collectAsStateWithLifecycle()
    val artistDetailSongs by viewModel.artistDetailSongs.collectAsStateWithLifecycle()
    val playlistDetail by viewModel.playlistDetail.collectAsStateWithLifecycle()
    val playlistDetailSongs by viewModel.playlistDetailSongs.collectAsStateWithLifecycle()
    val albumLoading by viewModel.albumLoading.collectAsStateWithLifecycle()
    val currentPlatform by viewModel.activeSource.collectAsStateWithLifecycle()
    val albumDetail by viewModel.albumDetail.collectAsStateWithLifecycle()
    val albumDetailSongs by viewModel.albumDetailSongs.collectAsStateWithLifecycle()
    val podcastResults by viewModel.podcastResults.collectAsStateWithLifecycle()
    val podcastDetail by viewModel.podcastDetail.collectAsStateWithLifecycle()
    val podcastPrograms by viewModel.podcastPrograms.collectAsStateWithLifecycle()
    val musicSources by viewModel.musicSources.collectAsStateWithLifecycle()
    val activeSourceId by viewModel.activeSourceId.collectAsStateWithLifecycle()
    val recommendations by viewModel.recommendations.collectAsStateWithLifecycle()
    val charts by viewModel.charts.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val dailyRecommend by viewModel.dailyRecommend.collectAsStateWithLifecycle()
    val radio by viewModel.radio.collectAsStateWithLifecycle()
    val userPlaylists by viewModel.userPlaylists.collectAsStateWithLifecycle()
    val recommendPlaylists by viewModel.recommendPlaylists.collectAsStateWithLifecycle()
    val dailyPodcasts by viewModel.dailyPodcasts.collectAsStateWithLifecycle()
    val expandedPlaylistId by viewModel.expandedPlaylistId.collectAsStateWithLifecycle()
    val expandedPlaylistSongs by viewModel.expandedPlaylistSongs.collectAsStateWithLifecycle()
    val detailLoading by viewModel.detailLoading.collectAsStateWithLifecycle()

    val messageRes by viewModel.messageRes.collectAsStateWithLifecycle()
    val fetchingSongId by viewModel.fetchingSongId.collectAsStateWithLifecycle()
    val hiddenModules by viewModel.hiddenModules.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val loadFailed by viewModel.loadFailed.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isVideo = isVideoSource(activeSourceId)

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var lastSource by rememberSaveable { mutableStateOf(activeSourceId) }
    val tabState = rememberSaveableStateHolder()
    androidx.activity.compose.BackHandler(pageActive && playlistDetail != null) { viewModel.closePlaylist() }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showPlatformDialog by remember { mutableStateOf(false) }

    LaunchedEffect(messageRes) {
        messageRes?.let {
            Toast.makeText(context, context.getString(it), Toast.LENGTH_SHORT).show()
            viewModel.consumeMessage()
        }
    }

    // 切换平台（音源↔视频源）后回到首个标签，避免停留在已不存在的标签
    LaunchedEffect(activeSourceId) {
        if (lastSource == activeSourceId) return@LaunchedEffect
        lastSource = activeSourceId
        selectedTab = 0
        viewModel.setSearchTab(0)
    }

    // 播放页歌曲信息点歌手/专辑 → 携带关键词跳到发现页搜索
    LaunchedEffect(searchRequest) {
        searchRequest?.let { (_, query) ->
            if (query.isNotBlank()) {
                selectedTab = 0
                viewModel.closePlaylist()
                viewModel.onQueryChange(query)
                onSearchConsumed()
            }
        }
    }

    // 点击某首在线歌：当前可见列表整段成为播放队列
    val playSongs: (List<RemoteSong>, Int) -> Unit = { songs, index ->
        viewModel.playSongs(songs, index)
        onPlayRequested()
    }
    val playRecentEntries: (List<PlayHistoryEntity>, Int) -> Unit = { entries, index ->
        viewModel.playRecent(entries, index)
        onPlayRequested()
    }
    val playRadio: (List<RemoteSong>) -> Unit = { songs ->
        viewModel.playRadio(songs)
        onPlayRequested()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pageBackground()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            if (playlistDetail == null) {
                if (Styled) Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.ui_discover), Modifier.weight(1f), color = TextPrimary,
                        style = MaterialTheme.typography.headlineMedium, fontWeight = themeWeight(FontWeight.Bold))
                    PearlIcon(Icons.Filled.Tune, stringResource(R.string.discover_settings_title), { showSettingsDialog = true })
                }
                SearchBar(
                    query = query,
                    onQueryChange = viewModel::onQueryChange,
                    searching = searching,
                    onOpenSettings = { showSettingsDialog = true }
                )
            }
            val openedArtist = artistDetail
            val openedPlaylist = playlistDetail
            val openedAlbum = albumDetail
            val openedPodcast = podcastDetail
            when {
                openedArtist != null -> ArtistDetail(
                    artist = openedArtist,
                    songs = artistDetailSongs,
                    onBack = viewModel::closeArtist,
                    onPlay = playSongs
                )
                openedPlaylist != null -> PlaylistDetail(
                    playlist = openedPlaylist,
                    songs = playlistDetailSongs,
                    loading = detailLoading,
                    onRetry = viewModel::retryDetail,
                    onBack = viewModel::closePlaylist,
                    onPlay = playSongs
                )
                openedAlbum != null -> AlbumDetail(
                    album = openedAlbum,
                    source = currentPlatform, loading = albumLoading,
                    retry = { viewModel.openAlbum(openedAlbum) },
                    songs = albumDetailSongs,
                    onBack = viewModel::closeAlbum,
                    onPlay = playSongs
                )
                openedPodcast != null -> PodcastDetail(
                    podcast = openedPodcast,
                    songs = podcastPrograms,
                    onBack = viewModel::closePodcast,
                    onPlay = playSongs
                )
                query.isNotBlank() -> SearchResults(
                    searching = searching,
                    more = if (nextCursor==null) null else viewModel::moreSongs,
                    appending = appending,
                    searchTab = searchTab,
                    labels = if (isVideo) videoSearchTabLabels else searchTabLabels,
                    onTabChange = viewModel::setSearchTab,
                    songs = searchResults,
                    artists = artistResults,
                    playlists = playlistResults,
                    albums = albumResults,
                    podcasts = podcastResults,
                    isVideo = isVideo,
                    onPlay = playSongs,
                    onOpenArtist = viewModel::openArtist,
                    onOpenPlaylist = viewModel::openPlaylist,
                    onOpenAlbum = viewModel::openAlbum,
                    onOpenPodcast = viewModel::openPodcast
                )
                else -> {
                    if (isVideo) {
                        DiscoverTabRow(
                            selectedIndex = selectedTab,
                            labels = videoDiscoverTabLabels
                        ) { selectedTab = it }
                        when (selectedTab) {
                            0 -> VideoHotTab(
                                hot = recommendations,
                                loading = loading,
                                loadFailed = loadFailed,
                                onRefresh = viewModel::loadRecommendations,
                                onPlay = playSongs
                            )
                            1 -> VideoFavoritesTab(
                                userPlaylists = userPlaylists,
                                expandedPlaylistId = expandedPlaylistId,
                                expandedPlaylistSongs = expandedPlaylistSongs,
                                loading = loading,
                                loadFailed = loadFailed,
                                onRetry = viewModel::refresh,
                                onPlay = playSongs,
                                onTogglePlaylist = viewModel::toggleUserPlaylist
                            )
                            else -> VideoFeedTab(
                                feed = radio,
                                loading = loading,
                                loadFailed = loadFailed,
                                onRetry = viewModel::refresh,
                                onPlay = playSongs
                            )
                        }
                    } else {
                        DiscoverTabRow(
                            selectedIndex = selectedTab,
                            labels = discoverTabLabels
                        ) { selectedTab = it }
                        when (selectedTab) {
                            0 -> RecommendTab(recommendations, hiddenModules, loading, loadFailed, viewModel::refresh, playSongs)
                            1 -> DailyTab(dailyRecommend, if (activeSourceId == "qq") emptyList() else radio,
                                hiddenModules, loading, loadFailed, viewModel::refresh, playSongs, playRadio)
                            2 -> tabState.SaveableStateProvider("charts:$activeSourceId") {
                                ChartsTab(charts, hiddenModules, loading, loadFailed, viewModel::refresh, viewModel::openChart)
                            }
                            3 -> tabState.SaveableStateProvider("library:$activeSourceId") {
                                PlaylistsTab(userPlaylists, recent, hiddenModules, loading, loadFailed,
                                    viewModel::refresh, playRecentEntries, viewModel::openPlaylist, activeSourceId, pageActive)
                            }
                            else -> ExploreTab(
                                roam = radio,
                                dailyPodcasts = dailyPodcasts,
                                recommendPlaylists = recommendPlaylists,
                                loading = loading,
                                loadFailed = loadFailed,
                                onRetry = viewModel::refresh,
                                onPlay = playSongs,
                                onOpenPlaylist = viewModel::openPlaylist
                            )
                        }
                    }
                }
            }
        }

        if (fetchingSongId != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = discoveryBottom())
                    .clip(RoundedCornerShape(20.dp))
                    .then(if (Ios) Modifier.iosGlass(19.dp,opaque=true) else Modifier.background(DarkSurface))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = LocalAccentColor.current,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.discover_fetching_url),
                        color = TextPrimary,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }

    if (showSettingsDialog) {
        DiscoverSettingsDialog(
            platform = musicSources.firstOrNull { it.id == activeSourceId }?.displayNameRes,
            hiddenModules = hiddenModules,
            onToggle = viewModel::toggleModule,
            onOpenPlatformSwitch = {
                showSettingsDialog = false
                showPlatformDialog = true
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showPlatformDialog) {
        PlatformSwitchDialog(
            sources = musicSources,
            activeSourceId = activeSourceId,
            sourceFor = viewModel::sourceFor,
            onSelect = viewModel::setActiveSource,
            onDismiss = { showPlatformDialog = false }
        )
    }
}

private val discoverTabLabels = listOf(
    R.string.discover_tab_recommend,
    R.string.discover_tab_daily,
    R.string.discover_tab_charts,
    R.string.discover_tab_playlists,
    R.string.discover_tab_explore
)

/** 视频源（B站/YouTube）发现页标签：热门 + 收藏夹 + 动态，不显示音乐向的推荐/每日/排行榜/歌单。 */
private val videoDiscoverTabLabels = listOf(
    R.string.discover_tab_hot,
    R.string.discover_tab_favorites,
    R.string.discover_tab_feed
)

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    searching: Boolean,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text(stringResource(R.string.discover_search_hint), color = TextHint) },
            leadingIcon = {
                Icon(Icons.Filled.Search, null, tint = TextSecondary)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Filled.Close, stringResource(R.string.common_clear), tint = TextSecondary)
                    }
                } else if (searching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = LocalAccentColor.current,
                        strokeWidth = 2.dp
                    )
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = LocalAccentColor.current,
                unfocusedBorderColor = DarkSurfaceVariant,
                focusedContainerColor = DarkSurface,
                unfocusedContainerColor = DarkSurface,
                cursorColor = LocalAccentColor.current,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )
        if (!Styled) IconButton(onClick = onOpenSettings) {
            Icon(Icons.Filled.Settings, stringResource(R.string.discover_settings_title), tint = TextSecondary)
        }
    }
}

@Composable
private fun DiscoverTabRow(
    selectedIndex: Int,
    labels: List<Int>,
    onSelect: (Int) -> Unit
) {
    val accent = LocalAccentColor.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { i, labelRes ->
            val selected = i == selectedIndex
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .then(if(Ios && selected) Modifier.iosGlass(19.dp,main=true) else Modifier)
                    .background(if (selected && !Styled) accent.copy(alpha = 0.18f) else Color.Transparent)
                    .appleClickable { onSelect(i) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                if (!Ios && Styled && selected) Box(Modifier.align(Alignment.BottomCenter).width(24.dp).height(3.dp)
                    .background(accent, RoundedCornerShape(2.dp)))
                Text(
                    stringResource(labelRes),
                    color = if (selected) accent else TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

private val searchTabLabels = listOf(
    R.string.discover_search_tab_songs,
    R.string.discover_search_tab_artists,
    R.string.discover_search_tab_playlists,
    R.string.discover_search_tab_albums,
    R.string.discover_search_tab_podcast
)

/** 视频源搜索标签：只有视频 + 博主，不提供歌曲/歌手/歌单。 */
private val videoSearchTabLabels = listOf(
    R.string.discover_search_tab_video,
    R.string.discover_search_tab_uploader
)

@Composable
private fun SearchResults(
    more: (() -> Unit)?, appending: Boolean,
    searching: Boolean,
    searchTab: Int,
    labels: List<Int>,
    onTabChange: (Int) -> Unit,
    songs: List<RemoteSong>,
    artists: List<RemoteArtist>,
    playlists: List<RemotePlaylist>,
    albums: List<RemoteAlbum>,
    podcasts: List<RemotePlaylist>,
    isVideo: Boolean,
    onPlay: (List<RemoteSong>, Int) -> Unit,
    onOpenArtist: (RemoteArtist) -> Unit,
    onOpenPlaylist: (RemotePlaylist) -> Unit,
    onOpenAlbum: (RemoteAlbum) -> Unit,
    onOpenPodcast: (RemotePlaylist) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        SearchTabRow(searchTab, labels, onTabChange)
        if (searching) {
            CenteredLoading()
        } else {
            when (searchTab) {
                1 -> SearchArtistList(
                    artists,
                    onOpenArtist,
                    emptyText = stringResource(if (isVideo) R.string.discover_no_uploader else R.string.discover_no_artist)
                )
                2 -> SearchPlaylistList(playlists, onOpenPlaylist)
                3 -> SearchAlbumList(albums, onOpenAlbum)
                4 -> SearchPodcastList(podcasts, onOpenPodcast)
                else -> SearchSongList(songs, onPlay, more, appending)
            }
        }
    }
}

@Composable
private fun SearchTabRow(selectedIndex: Int, labels: List<Int>, onSelect: (Int) -> Unit) {
    val accent = LocalAccentColor.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        labels.forEachIndexed { i, labelRes ->
            val selected = i == selectedIndex
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .then(if(Ios && selected) Modifier.iosGlass(19.dp,main=true) else Modifier)
                    .background(if (selected && !Styled) accent.copy(alpha = 0.18f) else Color.Transparent)
                    .appleClickable { onSelect(i) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    stringResource(labelRes),
                    color = if (selected) accent else TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun SearchSongList(songs: List<RemoteSong>, onPlay: (List<RemoteSong>, Int) -> Unit, more: (() -> Unit)?, appending: Boolean) {
    if (songs.isEmpty()) {
        EmptyState(stringResource(R.string.discover_no_results))
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
    ) {
        itemsIndexed(songs, key = { i, it -> "$i:${it.sourceId}:${it.id}" }) { index, song ->
            SongRow(song = song, onPlay = { onPlay(songs, index) })
        }
        if (more!=null) item {
            TextButton(onClick=more,enabled=!appending,modifier=Modifier.fillMaxWidth()) {
                Text(stringResource(if(appending) R.string.discover_loading else R.string.more_tracks))
            }
        }
    }
}

@Composable
private fun SearchArtistList(artists: List<RemoteArtist>, onOpenArtist: (RemoteArtist) -> Unit, emptyText: String) {
    if (artists.isEmpty()) {
        EmptyState(emptyText)
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
    ) {
        itemsIndexed(artists, key = { _, it -> "artist:${it.id}" }) { _, artist ->
            ArtistRow(artist = artist, onClick = { onOpenArtist(artist) })
        }
    }
}

@Composable
private fun SearchPlaylistList(playlists: List<RemotePlaylist>, onOpenPlaylist: (RemotePlaylist) -> Unit) {
    if (playlists.isEmpty()) {
        EmptyState(stringResource(R.string.discover_no_results))
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
    ) {
        itemsIndexed(playlists, key = { _, it -> "spl:${it.id}" }) { _, playlist ->
            SearchPlaylistRow(name = playlist.name, coverUrl = playlist.coverUrl, onClick = { onOpenPlaylist(playlist) })
        }
    }
}

@Composable
private fun SearchAlbumList(albums: List<RemoteAlbum>, onOpenAlbum: (RemoteAlbum) -> Unit) {
    if (albums.isEmpty()) {
        EmptyState(stringResource(R.string.discover_no_results))
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
    ) {
        itemsIndexed(albums, key = { _, it -> "album:${it.id}" }) { _, album ->
            AlbumRow(album = album, onClick = { onOpenAlbum(album) })
        }
    }
}

@Composable
private fun SearchPodcastList(podcasts: List<RemotePlaylist>, onOpenPodcast: (RemotePlaylist) -> Unit) {
    if (podcasts.isEmpty()) {
        EmptyState(stringResource(R.string.discover_no_results))
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
    ) {
        itemsIndexed(podcasts, key = { _, it -> "podcast:${it.id}" }) { _, podcast ->
            SearchPlaylistRow(name = podcast.name, coverUrl = podcast.coverUrl, onClick = { onOpenPodcast(podcast) })
        }
    }
}

@Composable
private fun AlbumRow(album: RemoteAlbum, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .appleClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Cover(coverUrl = album.coverUrl)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                album.name,
                color = TextPrimary,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (album.artist.isNotBlank()) {
                Text(
                    album.artist,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(Icons.Filled.ChevronRight, null, tint = TextHint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ArtistRow(artist: RemoteArtist, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .appleClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Cover(coverUrl = artist.coverUrl)
        Spacer(Modifier.width(12.dp))
        Text(
            artist.name,
            color = TextPrimary,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.Filled.ChevronRight, null, tint = TextHint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SearchPlaylistRow(name: String, coverUrl: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .appleClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Cover(coverUrl = coverUrl)
        Spacer(Modifier.width(12.dp))
        Text(
            name,
            color = TextPrimary,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.Filled.ChevronRight, null, tint = TextHint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun CenteredLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = LocalAccentColor.current)
    }
}

/** 推荐标签：热门推荐（视频源渲染为横滑视频架，音乐源为纵向列表）。 */
@Composable
private fun RecommendTab(
    recommendations: List<RemoteSong>,
    hiddenModules: Set<String>,
    loading: Boolean,
    loadFailed: Boolean,
    onRetry: () -> Unit,
    onPlay: (List<RemoteSong>, Int) -> Unit
) {
    if (DiscoverModule.RECOMMEND in hiddenModules) {
        EmptyTab()
        return
    }
    if (recommendations.isEmpty()) {
        ModuleEmptyState(loading, loadFailed, onRetry)
        return
    }
    if (isVideoSource(recommendations.first().sourceId)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
        ) {
            item { VideoShelf(recommendations, onPlay) }
        }
        return
    }
    val featured = Styled
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
    ) {
        if (featured) item(key = "spotlight") {
            val song = recommendations.first()
            Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)
                .panel().clip(themeShape())
                .background(Brush.linearGradient(if (Ios || Illustrated) listOf(DarkSurface,DarkSurfaceVariant) else listOf(Color(0xFFF0EDFF), Color(0xFFB4BAF6))))
                .appleClickable { onPlay(recommendations, 0) }) {
                if (!song.coverUrl.isNullOrBlank()) AsyncImage(model = song.coverUrl, contentDescription = null,
                    contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                Row(Modifier.fillMaxWidth().heightIn(min = 144.dp).background(Brush.horizontalGradient(
                    if (Ios || Illustrated) listOf(DarkSurface, DarkSurface.copy(.92f), DarkSurface.copy(.1f)) else listOf(Color(0xFFF1EFFF), Color(0xDDE6E4FF), Color(0x11534CBA)))).padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.discover_recommendations), color = if (Ios || Illustrated) LocalAccentColor.current else Color(0xFF594BBF),
                            style = MaterialTheme.typography.labelMedium)
                        Text(song.title, Modifier.padding(vertical = 6.dp), maxLines = 2, overflow = TextOverflow.Ellipsis,
                            color = if (Ios || Illustrated) TextPrimary else Color(0xFF2D314C), fontSize = 20.sp, fontWeight = themeWeight(FontWeight.Bold))
                        Text(song.artist, color = if (Ios || Illustrated) TextSecondary else Color(0xFF505574), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(18.dp))
                    Icon(Icons.Filled.PlayArrow, stringResource(R.string.play_play),
                        Modifier.size(50.dp).background(if (Ios || Illustrated) DarkSurface else LocalThemeColors.current.surface, themeShape(26.dp)).padding(10.dp), tint = if (Ios || Illustrated) LocalAccentColor.current else Iris)
                }
            }
        }
        itemsIndexed(recommendations, key = { _, it -> "rec:${it.sourceId}:${it.id}" }) { index, song ->
            if (!featured || index != 0) SongRow(song = song, onPlay = { onPlay(recommendations, index) })
        }
    }
}

/** 每日标签：每日推荐 + 电台，整段拼接成队列。 */
@Composable
private fun DailyTab(
    dailyRecommend: List<RemoteSong>,
    radio: List<RemoteSong>,
    hiddenModules: Set<String>,
    loading: Boolean,
    loadFailed: Boolean,
    onRetry: () -> Unit,
    onPlay: (List<RemoteSong>, Int) -> Unit,
    onPlayRadio: (List<RemoteSong>) -> Unit
) {
    val daily = if (DiscoverModule.DAILY in hiddenModules) emptyList() else dailyRecommend
    val radioList = if (DiscoverModule.RADIO in hiddenModules) emptyList() else radio
    if (daily.isEmpty() && radioList.isEmpty()) {
        // 两个子模块都被用户隐藏 → 空态；否则是加载失败/未登录/暂无数据
        if (DiscoverModule.DAILY in hiddenModules && DiscoverModule.RADIO in hiddenModules) EmptyTab()
        else ModuleEmptyState(loading, loadFailed, onRetry)
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
    ) {
        // 电台：长椭圆按钮，点进去自动进入电台播放（不再在下方展开歌曲）
        if (radioList.isNotEmpty()) {
            item { RadioPlayButton(onClick = { onPlayRadio(radioList) }) }
        }
        // 每日推荐：电台下方的歌曲列表
        if (daily.isNotEmpty()) {
            item { SectionHeader(stringResource(if (daily.first().sourceId == "qq") R.string.qq_new_songs
                else R.string.discover_daily_recommend)) }
            itemsIndexed(daily, key = { _, it -> "daily:${it.sourceId}:${it.id}" }) { index, song ->
                SongRow(song = song, onPlay = { onPlay(daily, index) })
            }
        }
    }
}

/** 电台入口：长椭圆按钮，点击后自动进入电台并从第一首开始播放。 */
@Composable
private fun RadioPlayButton(onClick: () -> Unit) {
    val accent = LocalAccentColor.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(accent.copy(alpha = 0.18f))
            .appleClickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.PlayArrow, stringResource(R.string.discover_radio), tint = accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.discover_radio), color = accent, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.SemiBold))
    }
}

@Composable
private fun ChartsTab(
    charts: List<RemoteChart>, hiddenModules: Set<String>, loading: Boolean,
    loadFailed: Boolean, onRetry: () -> Unit, onOpen: (RemoteChart) -> Unit
) {
    if (DiscoverModule.CHARTS in hiddenModules) return EmptyTab()
    if (charts.isEmpty()) return ModuleEmptyState(loading, loadFailed, onRetry)
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.widthIn(max = 530.dp).fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 12.dp, end = 18.dp, bottom = discoveryBottom()),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        itemsIndexed(charts, key = { index, chart -> "$index:${chart.id}" }) { _, chart ->
            CollectionTile(chart.name, chart.coverUrl, Modifier.fillMaxWidth()) { onOpen(chart) }
        }
    }
}

@Composable
private fun PlaylistsTab(
    userPlaylists: List<RemotePlaylist>, recent: List<PlayHistoryEntity>, hiddenModules: Set<String>,
    loading: Boolean, loadFailed: Boolean, onRetry: () -> Unit,
    onPlayRecent: (List<PlayHistoryEntity>, Int) -> Unit,
    onOpen: (RemotePlaylist) -> Unit, source: String, pageActive: Boolean
) {
    val playlists = if (DiscoverModule.PLAYLISTS in hiddenModules) emptyList() else userPlaylists
    val history = if (DiscoverModule.RECENT in hiddenModules) emptyList() else recent
    if (playlists.isEmpty() && history.isEmpty()) {
        if (DiscoverModule.PLAYLISTS in hiddenModules && DiscoverModule.RECENT in hiddenModules) EmptyTab()
        else ModuleEmptyState(loading, loadFailed, onRetry)
        return
    }
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val visible = when {
        playlists.isEmpty() -> 2
        history.isEmpty() && mode == 2 -> 0
        else -> mode
    }
    val views = rememberSaveableStateHolder()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(R.string.library_map, R.string.library_list, R.string.discover_recent).forEachIndexed { index, label ->
                if ((index == 2 && history.isNotEmpty()) || (index != 2 && playlists.isNotEmpty())) {
                    TextButton(onClick = { mode = index }) {
                        Text(stringResource(label), color = if (visible == index) LocalAccentColor.current else TextSecondary,
                            fontWeight = if (visible == index) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            if (visible != 2) Text(playlists.size.toString(), color = TextSecondary, fontSize = 13.sp)
        }
        views.SaveableStateProvider(visible) {
            when (visible) {
                0 -> PlaylistMap(playlists, source, discoveryBottom(), pageActive, onOpen)
                1 -> SearchPlaylistList(playlists, onOpen)
                else -> LazyColumn(contentPadding = PaddingValues(bottom = discoveryBottom())) {
                    itemsIndexed(history, key = { _, it -> "recent:${it.id}" }) { i, entry ->
                        RecentRow(entry) { onPlayRecent(history, i) }
                    }
                }
            }
        }
    }
}

/** 探索标签：漫游 + 每日播客 + 歌单推荐，每类最多 5 个。 */
@Composable
private fun ExploreTab(
    roam: List<RemoteSong>,
    dailyPodcasts: List<RemoteSong>,
    recommendPlaylists: List<RemotePlaylist>,
    loading: Boolean,
    loadFailed: Boolean,
    onRetry: () -> Unit,
    onPlay: (List<RemoteSong>, Int) -> Unit,
    onOpenPlaylist: (RemotePlaylist) -> Unit
) {
    val roamList = if (roam.firstOrNull()?.sourceId == "qq") roam else roam.take(5)
    if (roamList.isEmpty() && dailyPodcasts.isEmpty() && recommendPlaylists.isEmpty()) {
        ModuleEmptyState(loading, loadFailed, onRetry)
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
    ) {
        if (roamList.isNotEmpty()) {
            item { SectionHeader(stringResource(if (roamList.first().sourceId == "qq") R.string.qq_rising
                else R.string.discover_explore_roam)) }
            itemsIndexed(roamList, key = { _, it -> "explore_roam:${it.sourceId}:${it.id}" }) { index, song ->
                SongRow(song = song, onPlay = { onPlay(roam, index) })
            }
        }
        if (dailyPodcasts.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.discover_explore_daily_podcast)) }
            itemsIndexed(dailyPodcasts, key = { _, it -> "explore_podcast:${it.sourceId}:${it.id}" }) { index, song ->
                SongRow(song = song, onPlay = { onPlay(dailyPodcasts, index) })
            }
        }
        if (recommendPlaylists.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.discover_explore_playlist_recommend)) }
            recommendPlaylists.forEach { playlist ->
                item(key = "explore_pl:${playlist.id}") {
                    SearchPlaylistRow(name = playlist.name, coverUrl = playlist.coverUrl, onClick = { onOpenPlaylist(playlist) })
                }
            }
        }
    }
}

/** 播客详情：电台节目列表（可播放）。 */
@Composable
private fun PodcastDetail(
    podcast: RemotePlaylist,
    songs: List<RemoteSong>,
    onBack: () -> Unit,
    onPlay: (List<RemoteSong>, Int) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        DetailHeader(title = podcast.name, coverUrl = podcast.coverUrl, onBack = onBack)
        if (songs.isEmpty()) {
            CenteredLoading()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
            ) {
                itemsIndexed(songs, key = { i, it -> "$i:${it.sourceId}:${it.id}" }) { index, song ->
                    SongRow(song = song, onPlay = { onPlay(songs, index) })
                }
            }
        }
    }
}

/** 视频源「热门」标签：最多 10 条热门视频，右上角可刷新随机重新分配。 */
@Composable
private fun VideoHotTab(
    hot: List<RemoteSong>,
    loading: Boolean,
    loadFailed: Boolean,
    onRefresh: () -> Unit,
    onPlay: (List<RemoteSong>, Int) -> Unit
) {
    if (hot.isEmpty()) {
        ModuleEmptyState(loading, loadFailed, onRefresh)
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
    ) {
        item(key = "video_hot_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.discover_tab_hot),
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = themeWeight(FontWeight.SemiBold),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, stringResource(R.string.discover_refresh), tint = TextSecondary)
                }
            }
        }
        itemsIndexed(hot, key = { _, it -> "hot:${it.sourceId}:${it.id}" }) { index, song ->
            SongRow(song = song, onPlay = { onPlay(hot, index) })
        }
    }
}

/** 视频源「收藏夹」标签：折叠的收藏夹列表。 */
@Composable
private fun VideoFavoritesTab(
    userPlaylists: List<RemotePlaylist>,
    expandedPlaylistId: String?,
    expandedPlaylistSongs: List<RemoteSong>,
    loading: Boolean,
    loadFailed: Boolean,
    onRetry: () -> Unit,
    onPlay: (List<RemoteSong>, Int) -> Unit,
    onTogglePlaylist: (RemotePlaylist) -> Unit
) {
    if (userPlaylists.isEmpty()) {
        ModuleEmptyState(loading, loadFailed, onRetry)
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
    ) {
        userPlaylists.forEach { playlist ->
            val expanded = expandedPlaylistId == playlist.id
            item(key = "vfav_header:${playlist.id}") {
                PlaylistRow(
                    name = playlist.name,
                    coverUrl = playlist.coverUrl,
                    expanded = expanded,
                    onClick = { onTogglePlaylist(playlist) }
                )
            }
            if (expanded) {
                itemsIndexed(expandedPlaylistSongs, key = { _, it -> "vfav:${playlist.id}:${it.id}" }) { index, song ->
                    SongRow(song = song, onPlay = { onPlay(expandedPlaylistSongs, index) })
                }
            }
        }
    }
}

/** 视频源「动态」标签：动态流视频（视频源渲染为视频行）。 */
@Composable
private fun VideoFeedTab(
    feed: List<RemoteSong>,
    loading: Boolean,
    loadFailed: Boolean,
    onRetry: () -> Unit,
    onPlay: (List<RemoteSong>, Int) -> Unit
) {
    if (feed.isEmpty()) {
        ModuleEmptyState(loading, loadFailed, onRetry)
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
    ) {
        itemsIndexed(feed, key = { _, it -> "feed:${it.sourceId}:${it.id}" }) { index, song ->
            SongRow(song = song, onPlay = { onPlay(feed, index) })
        }
    }
}

@Composable
private fun PlatformSwitchDialog(
    sources: List<SourceConfig>,
    activeSourceId: String,
    sourceFor: (SourceConfig) -> MusicSource,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        sheet = true, scroll = true,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.discover_switch_platform_title), color = TextPrimary) },
        text = {
            Column {
                sources.forEach { config ->
                    val source = sourceFor(config)
                    val isLoggedIn by source.isLoggedIn.collectAsStateWithLifecycle()
                    val isActive = config.id == activeSourceId
                    val canSelect = isLoggedIn || !source.requiresLogin
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleClickable {
                                when {
                                    isActive -> onDismiss()
                                    canSelect -> { onSelect(config.id); onDismiss() }
                                    else -> Toast.makeText(
                                        context,
                                        context.getString(R.string.discover_login_required),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val stateColor = when {
                            isActive -> LocalAccentColor.current
                            isLoggedIn -> SuccessGreen
                            else -> TextHint
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isActive || isLoggedIn) stateColor else TextHint.copy(alpha = 0.4f))
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(config.displayNameRes),
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (isLoggedIn) stringResource(R.string.profile_logged_in)
                            else if (!source.requiresLogin) stringResource(R.string.discover_anonymous)
                            else stringResource(R.string.profile_not_logged_in),
                            color = stateColor,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close), color = TextSecondary) }
        },
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp)
    )
}

/** 歌手/歌单详情：上方大封面 + 下方歌曲列表。 */
@Composable
private fun ArtistDetail(
    artist: RemoteArtist,
    songs: List<RemoteSong>,
    onBack: () -> Unit,
    onPlay: (List<RemoteSong>, Int) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        DetailHeader(title = artist.name, coverUrl = artist.coverUrl, onBack = onBack)
        if (songs.isEmpty()) {
            CenteredLoading()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
            ) {
                itemsIndexed(songs, key = { i, it -> "$i:${it.sourceId}:${it.id}" }) { index, song ->
                    SongRow(song = song, onPlay = { onPlay(songs, index) })
                }
            }
        }
    }
}

@Composable
private fun PlaylistDetail(
    playlist: RemotePlaylist, songs: List<RemoteSong>, loading: Boolean,
    onRetry: () -> Unit, onBack: () -> Unit, onPlay: (List<RemoteSong>, Int) -> Unit
) {
    val state = androidx.compose.foundation.lazy.rememberLazyListState()
    val quiet = LowMotion
    val compactTitle by remember(state) { androidx.compose.runtime.derivedStateOf { state.firstVisibleItemIndex > 0 } }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.common_back), tint = TextPrimary)
            }
            Text(if (compactTitle) playlist.name else "", Modifier.weight(1f), color = TextPrimary, maxLines = 1,
                overflow = TextOverflow.Ellipsis, fontWeight = themeWeight(FontWeight.Bold), fontSize = 18.sp)
            if (songs.isNotEmpty()) TextButton({ onPlay(songs, 0) }) {
                Text(stringResource(if ((playlist.publicTrackCount ?: 0) > songs.size)
                    R.string.kugou_preview_play else R.string.playlist_play_all), color = LocalAccentColor.current)
            }
        }
        LazyColumn(state = state, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = discoveryBottom())) {
            item(key = "hero") {
                Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(176.dp).graphicsLayer {
                        if (!quiet && state.firstVisibleItemIndex == 0) {
                            val progress = (state.firstVisibleItemScrollOffset / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            alpha = 1f - progress
                            scaleX = 1f - progress * .18f
                            scaleY = scaleX
                        }
                    }.clip(themeShape(20.dp))) {
                        CollectionCover(playlist.coverUrl)
                    }
                    Text(playlist.name, Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp),
                        fontWeight = themeWeight(FontWeight.Bold), color = TextPrimary, fontSize = 20.sp)
                    playlist.publicTrackCount?.takeIf { !loading && songs.isNotEmpty() && it > songs.size }?.let {
                        Text(stringResource(R.string.kugou_preview, songs.size, it),
                            Modifier.padding(12.dp), color = TextSecondary, fontSize = 13.sp)
                    }
                }
            }
            if (songs.isEmpty()) item {
                Box(Modifier.fillMaxWidth().height(132.dp), contentAlignment = Alignment.Center) {
                    if (loading) CenteredLoading() else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.library_no_tracks), color = TextSecondary)
                        TextButton(onRetry) { Text(stringResource(R.string.discover_retry), color = LocalAccentColor.current) }
                    }
                }
            }
            itemsIndexed(songs, key = { i, song -> "$i:${song.id}" }) { i, song ->
                SongRow(song = song, onPlay = { onPlay(songs, i) })
            }
        }
    }
}

@Composable
private fun AlbumDetail(
    album: RemoteAlbum, source: MusicSource, loading: Boolean, retry: () -> Unit,
    songs: List<RemoteSong>,
    onBack: () -> Unit,
    onPlay: (List<RemoteSong>, Int) -> Unit
) {
    var details by remember(source, album.id) { mutableStateOf(false) }
    if (details) AlbumInfoDialog(source, album, songs.size) { details = false }
    Column(Modifier.fillMaxSize()) {
        DetailHeader(title = album.name, coverUrl = album.coverUrl, onBack = onBack, onCover = { details = true })
        if (album.artist.isNotBlank()) {
            Text(
                album.artist,
                color = TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)
            )
        }
        if (songs.isEmpty()) {
            ModuleEmptyState(loading, !loading, retry)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = discoveryBottom())
            ) {
                itemsIndexed(songs, key = { i, it -> "$i:${it.sourceId}:${it.id}" }) { index, song ->
                    SongRow(song = song, onPlay = { onPlay(songs, index) })
                }
            }
        }
    }
}

@Composable
private fun DetailHeader(title: String, coverUrl: String?, onBack: () -> Unit, onCover: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            BigCover(coverUrl)
            if (onCover != null) {
                Box(Modifier.fillMaxSize().appleClickable { onCover() }, contentAlignment = Alignment.BottomEnd) {
                    Text(stringResource(R.string.album_info), color = Color.White, fontSize = 13.sp,
                        modifier = Modifier.padding(12.dp).clip(CircleShape).background(Color.Black.copy(alpha = .55f))
                            .padding(horizontal = 14.dp, vertical = 8.dp))
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.common_back), tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
        Text(
            title,
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = themeWeight(FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun BigCover(coverUrl: String?) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (Ios) Modifier.iosGlass(19.dp,opaque=true) else Modifier.background(DarkSurface)),
        contentAlignment = Alignment.Center
    ) {
        if (coverUrl.isNullOrBlank()) {
            Icon(Icons.Filled.MusicNote, null, tint = TextSecondary, modifier = Modifier.size(64.dp))
        } else {
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun DiscoverSettingsDialog(
    platform: Int?,
    hiddenModules: Set<String>,
    onToggle: (String) -> Unit,
    onOpenPlatformSwitch: () -> Unit,
    onDismiss: () -> Unit
) {
    val modules = listOf(
        DiscoverModule.RECOMMEND to R.string.discover_recommendations,
        DiscoverModule.DAILY to R.string.discover_daily_recommend,
        DiscoverModule.RADIO to R.string.discover_radio,
        DiscoverModule.CHARTS to R.string.discover_charts,
        DiscoverModule.PLAYLISTS to R.string.discover_user_playlists,
        DiscoverModule.RECENT to R.string.discover_recent
    )
    AlertDialog(
        sheet = true,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.discover_settings_title), color = TextPrimary) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                // 「换平台」从标签栏迁入设置：点击关闭本对话框并打开平台选择。
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleClickable(onClick = onOpenPlatformSwitch)
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.discover_switch_platform),
                        color = TextPrimary,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (Styled && platform != null) Text(stringResource(platform), color = LocalAccentColor.current, fontSize = 13.sp)
                    Icon(Icons.Filled.ChevronRight, null, tint = TextHint, modifier = Modifier.size(18.dp))
                }
                modules.forEach { (key, labelRes) ->
                    val visible = key !in hiddenModules
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (Styled) {
                            val symbols = listOf(Icons.Filled.AutoAwesome, Icons.Filled.Today, Icons.Filled.Leaderboard,
                                Icons.AutoMirrored.Filled.QueueMusic, Icons.Filled.Explore, Icons.Filled.History)
                            Icon(symbols.getOrElse(modules.indexOf(key to labelRes)) { Icons.Filled.MusicNote }, null,
                                Modifier.padding(end = 12.dp).size(20.dp), tint = if (visible) LocalAccentColor.current else TextHint)
                        }
                        Text(stringResource(labelRes), color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Switch(
                            checked = visible,
                            onCheckedChange = { onToggle(key) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = LocalAccentColor.current,
                                checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f)
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close), color = TextSecondary) }
        },
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        color = TextPrimary,
        fontSize = 16.sp,
        fontWeight = themeWeight(FontWeight.Bold),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
    )
}

@Composable
private fun EmptyTab() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.discover_empty_tab), color = TextHint, fontSize = 14.sp)
    }
}

/** 模块空态：加载中显示进度，加载失败显示重试按钮，否则显示「暂无内容」。
 *  用于区分「用户主动隐藏」「断网失败」「确实无数据」三种情况，避免模块无端"消失"。 */
@Composable
private fun ModuleEmptyState(loading: Boolean, loadFailed: Boolean, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            when {
                loading -> {
                    CircularProgressIndicator(color = LocalAccentColor.current)
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.discover_loading), color = TextHint, fontSize = 14.sp)
                }
                loadFailed -> {
                    Text(stringResource(R.string.discover_load_failed), color = TextSecondary, fontSize = 14.sp)
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onRetry) {
                        Text(stringResource(R.string.discover_retry), color = LocalAccentColor.current)
                    }
                }
                else -> Text(stringResource(R.string.discover_empty_tab), color = TextHint, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun PlaylistRow(name: String, coverUrl: String?, expanded: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .appleClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Cover(coverUrl = coverUrl)
        Spacer(Modifier.width(12.dp))
        Text(
            name,
            color = TextPrimary,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "playlistChevron")
        Icon(
            Icons.Filled.ExpandMore,
            contentDescription = null,
            tint = if (expanded) LocalAccentColor.current else TextHint,
            modifier = Modifier
                .size(18.dp)
                .rotate(rotation)
        )
    }
}

/** 在线歌曲行：视频源渲染为视频行（封面+时长角标+上传者+发布时间），否则音乐行。 */
@Composable
private fun SongRow(song: RemoteSong, onPlay: () -> Unit) {
    if (isVideoSource(song.sourceId)) VideoRow(song, onPlay) else MusicSongRow(song, onPlay)
}

@Composable
private fun MusicSongRow(song: RemoteSong, onPlay: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .appleClickable(onClick = onPlay)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Cover(coverUrl = song.coverUrl)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                color = TextPrimary,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (song.artist.isNotBlank()) {
                Text(
                    song.artist,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (song.durationMs > 0) {
            Text(
                formatDuration(song.durationMs),
                color = TextHint,
                fontSize = 12.sp
            )
        }
    }
}

/** 视频行：封面（16:9 + 时长角标）+ 名称/上传者/发布时间。 */
@Composable
private fun VideoRow(song: RemoteSong, onPlay: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .appleClickable(onClick = onPlay)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(112.dp)
                .height(63.dp)
                .clip(RoundedCornerShape(8.dp))
                .then(if (Ios) Modifier.iosGlass(19.dp,opaque=true) else Modifier.background(DarkSurface)),
            contentAlignment = Alignment.Center
        ) {
            if (song.coverUrl.isNullOrBlank()) {
                Icon(Icons.Filled.MusicNote, null, tint = TextSecondary, modifier = Modifier.size(24.dp))
            } else {
                AsyncImage(
                    model = song.coverUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (song.durationMs > 0) {
                Text(
                    formatDuration(song.durationMs),
                    color = Color.White,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                color = TextPrimary,
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val publish = formatPublishTime(song.publishTime)
            Text(
                buildString {
                    append(song.artist)
                    if (publish.isNotBlank()) append(" · ").append(publish)
                }.ifBlank { stringResource(R.string.discover_unknown_uploader) },
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** 横滑视频架（推荐模块，视频源）。 */
@Composable
private fun VideoShelf(songs: List<RemoteSong>, onPlay: (List<RemoteSong>, Int) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(songs, key = { _, it -> "shelf:${it.sourceId}:${it.id}" }) { index, song ->
            VideoCard(song = song, onClick = { onPlay(songs, index) })
        }
    }
}

@Composable
private fun VideoCard(song: RemoteSong, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(150.dp)
            .appleClickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(10.dp))
                .then(if (Ios) Modifier.iosGlass(19.dp,opaque=true) else Modifier.background(DarkSurface)),
            contentAlignment = Alignment.Center
        ) {
            if (song.coverUrl.isNullOrBlank()) {
                Icon(Icons.Filled.MusicNote, null, tint = TextSecondary, modifier = Modifier.size(24.dp))
            } else {
                AsyncImage(
                    model = song.coverUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (song.durationMs > 0) {
                Text(
                    formatDuration(song.durationMs),
                    color = Color.White,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            song.title,
            color = TextPrimary,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (song.artist.isNotBlank()) {
            Text(
                song.artist,
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentRow(entry: PlayHistoryEntity, onPlay: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .appleClickable(onClick = onPlay)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .then(if (Ios) Modifier.iosGlass(19.dp,opaque=true) else Modifier.background(DarkSurface)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.MusicNote, null, tint = TextSecondary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                entry.audioTitle,
                color = TextPrimary,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (entry.audioArtist.isNotBlank()) {
                Text(
                    entry.audioArtist,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (entry.durationMs > 0) {
            Text(formatDuration(entry.durationMs), color = TextHint, fontSize = 12.sp)
        }
    }
}

@Composable
private fun Cover(coverUrl: String?) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .then(if (Ios) Modifier.iosGlass(19.dp,opaque=true) else Modifier.background(DarkSurface)),
        contentAlignment = Alignment.Center
    ) {
        if (coverUrl.isNullOrBlank()) {
            Icon(Icons.Filled.MusicNote, null, tint = TextSecondary, modifier = Modifier.size(22.dp))
        } else {
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun EmptyState(text: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Filled.Search,
                null,
                tint = TextHint,
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(text, color = TextHint, fontSize = 14.sp)
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%d:%02d".format(min, sec)
}

private fun isVideoSource(sourceId: String): Boolean = sourceId == "bilibili" || sourceId == "youtube"

/** 发布时间（毫秒时间戳 → "yyyy-MM-dd"；拿不到返回空串）。 */
private fun formatPublishTime(ms: Long): String {
    if (ms <= 0) return ""
    val c = java.util.Calendar.getInstance().apply { timeInMillis = ms }
    return "%04d-%02d-%02d".format(
        c.get(java.util.Calendar.YEAR),
        c.get(java.util.Calendar.MONTH) + 1,
        c.get(java.util.Calendar.DAY_OF_MONTH)
    )
}

internal val LocalFloatingPlayer = androidx.compose.runtime.compositionLocalOf { false }

@Composable
private fun discoveryBottom() = (if (LocalFloatingPlayer.current) 96.dp else 24.dp) +
    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

@Composable
private fun AlbumInfoDialog(source: MusicSource, album: RemoteAlbum, count: Int, close: () -> Unit) {
    var info by remember(source, album.id) { mutableStateOf<com.asmrhelper.domain.model.music.AlbumInfo?>(null) }
    var loading by remember { mutableStateOf(true) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(source, album.id, attempt) {
        loading = true
        info = try { source.albumInfo(album.id) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { null }
        loading = false
    }
    AlertDialog(onDismissRequest = close, scroll = false, sheet = true,
        title = { Text(album.name, color = TextPrimary) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (album.artist.isNotBlank()) Text(album.artist, color = LocalAccentColor.current)
                if (count > 0) Text(androidx.compose.ui.res.pluralStringResource(R.plurals.playlist_audio_count, count, count),
                    color = TextSecondary)
                if (loading) Text(stringResource(R.string.discover_loading), color = TextHint)
                else if (info == null) TextButton({ attempt++ }) { Text(stringResource(R.string.discover_retry)) }
                info?.let { data ->
                    listOf(R.string.song_info_publish to data.released, R.string.album_company to data.company,
                        R.string.album_language to data.language, R.string.album_type to data.type).forEach { (label, value) ->
                        if (value.isNotBlank() && value != "null") Row {
                            Text(stringResource(label), Modifier.width(100.dp), color = TextHint, fontSize = 13.sp)
                            Text(value, color = TextPrimary, fontSize = 14.sp)
                        }
                    }
                    if (data.description.isNotBlank() && data.description != "null") {
                        Text(data.description.trim(), color = TextSecondary, fontSize = 14.sp, lineHeight = 22.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(close) { Text(stringResource(R.string.common_close)) } }
    )
}

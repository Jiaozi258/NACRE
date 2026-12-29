package com.asmrhelper.ui.navigation
import androidx.compose.ui.draw.drawWithContent

import com.asmrhelper.ui.discover.DiscoveryPlayer
import com.asmrhelper.ui.discover.LocalFloatingPlayer
import com.asmrhelper.ui.discover.rememberPlayerScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.graphicsLayer
import com.asmrhelper.ui.studio.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import com.asmrhelper.ui.theme.*
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.scaleIn
import com.asmrhelper.ui.components.IosPageStack
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.widget.Toast
import com.asmrhelper.R
import com.asmrhelper.domain.model.PlaybackMode
import com.asmrhelper.ui.background.BackgroundGalleryScreen
import com.asmrhelper.ui.components.BatteryOptimizationDialog
import com.asmrhelper.ui.components.MiniPlayer
import com.asmrhelper.ui.components.ModeToggleButton
import com.asmrhelper.ui.discover.DiscoverScreen
import com.asmrhelper.ui.games.MiniGameOverlay
import com.asmrhelper.ui.history.HistoryScreen
import com.asmrhelper.ui.library.LibraryScreen
import com.asmrhelper.ui.play.MusicPlayScreen
import com.asmrhelper.ui.play.MusicNormalScreen
import com.asmrhelper.ui.play.PlayScreen
import com.asmrhelper.ui.play.PlayViewModel
import com.asmrhelper.ui.playlist.PlaylistScreen
import com.asmrhelper.ui.profile.ProfileScreen
import com.asmrhelper.ui.profile.ListenStatsScreen
import com.asmrhelper.ui.settings.MusicSourceSettingsScreen
import com.asmrhelper.ui.settings.SettingsScreen
import com.asmrhelper.ui.slideshow.ImageSlideshowContent
import com.asmrhelper.ui.sleep.SleepJournalScreen
import com.asmrhelper.ui.theme.DarkAppColors
import com.asmrhelper.ui.theme.LocalAppColors
import com.asmrhelper.ui.triggerpad.TriggerPadScreen
import com.asmrhelper.util.BatteryOptimizationHelper
import com.asmrhelper.util.ShareReceiver
import com.asmrhelper.util.ShortcutReceiver
import kotlinx.coroutines.launch

@Composable
fun AsmrNavHost(modifier: Modifier = Modifier) {
    var playSubScreen by remember { mutableStateOf<SubScreen?>(null) }
    var profileDetail by remember { mutableStateOf<SubScreen?>(null) }
    var libraryInitialTab by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var settingsFromProfile by remember { mutableStateOf(false) }
    // 从播放页歌曲信息点歌手/专辑 → 跳到发现页搜索（nonce 保证同关键词可重复触发）
    var discoverSearchRequest by remember { mutableStateOf<Pair<Long, String>?>(null) }
    var discoverSearchNonce by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // 打开播放页子页面：统一先把 Pager 滑回播放页（第 0 页）
    fun openSubScreen(sub: SubScreen?) {
        profileDetail = null
        playSubScreen = sub
        if (sub != null) scope.launch { pagerState.scrollToPage(0) }
    }

    // 从播放页歌曲信息点歌手/专辑 → 跳到发现页搜索
    fun searchFromPlay(query: String) {
        discoverSearchNonce++
        discoverSearchRequest = discoverSearchNonce to query
        scope.launch { pagerState.scrollToPage(1) }
    }

    // 从播放页菜单打开设置：退出时留在播放页
    fun openSettingsFromPlay() {
        settingsFromProfile = false
        openSubScreen(SubScreen.Settings)
    }

    // 从个人页打开设置：退出时回到个人页
    fun openSettingsFromProfile() {
        settingsFromProfile = true
        openSubScreen(SubScreen.Settings)
    }

    // 设置页退出：按来源回到播放页或个人页
    fun backFromSettings() {
        if (settingsFromProfile) scope.launch {
            pagerState.scrollToPage(2)
            playSubScreen = null
        } else playSubScreen = null
    }

    // 听歌统计页退出：始终回到个人页
    fun backFromListenStats() {
        scope.launch {
            pagerState.scrollToPage(2)
            playSubScreen = null
        }
    }

    val playViewModel: PlayViewModel = hiltViewModel()

    // Route Ximalaya separately so a shared book never reaches the video downloader.
    val shareUrl by ShareReceiver.pendingUrl.collectAsStateWithLifecycle()
    LaunchedEffect(shareUrl) {
        if (com.asmrhelper.ui.studio.XimaId.link(shareUrl) != null) {
            playViewModel.studio.bookShare = shareUrl.take(8192)
            playViewModel.studio.panel = com.asmrhelper.ui.studio.Panel.BOOKS
            ShareReceiver.consume()
        } else if (shareUrl.isNotEmpty()) {
            libraryInitialTab = 3
            openSubScreen(SubScreen.Library)
        }
    }

    // Observe app shortcut actions and auto-navigate
    val shortcutAction by ShortcutReceiver.pendingAction.collectAsStateWithLifecycle()
    LaunchedEffect(shortcutAction) {
        when (shortcutAction) {
            "resume" -> {
                openSubScreen(null)
                val audio = playViewModel.loadLastPlayback()
                if (audio != null) {
                    playViewModel.play(audio)
                }
            }
            "timer30" -> {
                openSubScreen(null)
                playViewModel.setTimerSeconds(30 * 60)
                val audio = playViewModel.loadLastPlayback()
                if (audio != null) {
                    playViewModel.play(audio)
                }
            }
            "favorites" -> {
                libraryInitialTab = 1 // "我的收藏" tab
                openSubScreen(SubScreen.Library)
            }
            "history" -> openSubScreen(SubScreen.History)
        }
        if (shortcutAction.isNotEmpty()) {
            ShortcutReceiver.consume()
        }
    }

    val studio = playViewModel.studio
    CompositionLocalProvider(LocalStudio provides studio) {
        StudioHost(studio)
        HorizontalPager(
            state = pagerState,
            modifier = modifier.fillMaxSize().background(DarkBackground),
            userScrollEnabled = profileDetail == null && !(Ios && playSubScreen == SubScreen.Settings && pagerState.currentPage == 0),
            pageSpacing = 0.dp
        ) { page ->
            val effect = if (LowMotion) 0 else LocalAppearance.current.pageMotion
            val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
            val ios = Ios
            val movement = if (effect == 0) Modifier else Modifier.graphicsLayer {
                val distance = pagerState.getOffsetDistanceInPages(page)
                val away = (-distance).coerceIn(0f, 1f)
                val sign = if (rtl) -1f else 1f
                if (!ios) {
                    translationX = sign * size.width * away * (if (effect==1) .36f else .68f)
                    if (effect==1) {
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (rtl) 1f else 0f,.5f)
                        rotationY = -sign * 26f * away
                        cameraDistance = size.width * 5f + 1f
                    }
                } else if (effect == 1) {
                    // The upper sheet unfolds from its outer edge. Keep the sheet
                    // behind it opaque and pinned until the fold is complete.
                    val fold = distance.coerceIn(0f, 1f)
                    translationX = -sign * size.width * distance.coerceIn(-1f, 1f)
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (rtl) 0f else 1f, .5f)
                    rotationY = sign * 86f * fold
                    cameraDistance = size.width * 3f + 1f
                    alpha = ((1f - fold) * 8f).coerceIn(0f, 1f)
                } else {
                    translationX = sign * size.width * away * .78f
                    // Scale inside the backing sheet to avoid exposing a seam.
                    scaleX = 1f - .055f * away
                    scaleY = scaleX
                }
            }.drawWithContent {
                drawContent()
                val away = (-pagerState.getOffsetDistanceInPages(page)).coerceIn(0f,1f)
                if (away>0f) drawRect(androidx.compose.ui.graphics.Color.Black,alpha=.18f*away)
            }
            Box(Modifier.fillMaxSize().then(movement)) {
                when (page) {
                    // ── 播放页 ──────────────────────────────────
                    0 -> PlayPage(
                        visible = pagerState.currentPage == 0 && studio.panel == null,
                        playSubScreen = playSubScreen,
                        libraryInitialTab = libraryInitialTab,
                        playViewModel = playViewModel,
                            onOpenSubScreen = ::openSubScreen,
                        onSetLibraryTab = { libraryInitialTab = it },
                        onOpenSettings = { openSettingsFromPlay() },
                        onBackFromSettings = { backFromSettings() },
                        onBackFromListenStats = { backFromListenStats() },
                        onSearch = ::searchFromPlay
                    )

                    // ── 发现页 ──────────────────────────────────
                    1 -> Box(Modifier.fillMaxSize().background(DarkBackground)) {
                        val playUiState by playViewModel.uiState.collectAsStateWithLifecycle()
                        val player = playUiState.playerState
                        val track = player.currentAudio
                        val openPlayer: () -> Unit = { scope.launch { pagerState.scrollToPage(0) } }
                        val compact = remember { mutableStateOf(false) }
                        val scroll = rememberPlayerScroll(compact)
                        CompositionLocalProvider(LocalFloatingPlayer provides (track != null)) {
                            DiscoverScreen(
                                modifier = Modifier.fillMaxSize().then(if (track != null) Modifier.nestedScroll(scroll) else Modifier),
                                searchRequest = discoverSearchRequest,
                                onSearchConsumed = { discoverSearchRequest = null },
                                pageActive = pagerState.currentPage == 1,
                                onPlayRequested = openPlayer
                            )
                        }
                        if (track != null) DiscoveryPlayer(
                            track, playUiState.displayTitle, player.isPlaying,
                            player.progressMs.toFloat() / player.durationMs.coerceAtLeast(1),
                            compact, { playViewModel.togglePlayPause() }, { playViewModel.next() }, openPlayer
                        )
                    }

                    // ── 主页 ────────────────────────────────────
                    2 -> IosPageStack(profileDetail, ::screenDepth, previous = parentOf(profileDetail),
                        pop = if (profileDetail == null) null else ({ profileDetail = parentOf(profileDetail) })
                    ) { detail ->
                        when (detail) {
                            SubScreen.Settings -> SettingsScreen(
                                onBack = { profileDetail = null },
                                onNavigateToHistory = { profileDetail = SubScreen.History },
                                onNavigateToMusicSources = { profileDetail = SubScreen.MusicSources }
                            )
                            SubScreen.MusicSources -> MusicSourceSettingsScreen(
                                onBack = { profileDetail = SubScreen.Settings })
                            SubScreen.History -> HistoryScreen(
                                onBack = { profileDetail = SubScreen.Settings },
                                onPlayAudio = { audio, queue -> playViewModel.playInQueue(audio, queue) })
                            SubScreen.ListenStats -> ListenStatsScreen(onBack = { profileDetail = null })
                            else -> ProfileScreen(
                                onNavigateToSettings = {
                                    if (ios) profileDetail = SubScreen.Settings else openSettingsFromProfile()
                                },
                                onNavigateToListenStats = {
                                    if (ios) profileDetail = SubScreen.ListenStats else openSubScreen(SubScreen.ListenStats)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // ── Battery optimization whitelist guidance ────────────
    // On Chinese ROMs, a properly implemented foreground service with
    // WakeLock is still killed ~10 min after screen-off unless the user
    // explicitly whitelists this app. Show this dialog at most a few times.
    val showBatteryDialog = remember { mutableStateOf(BatteryOptimizationHelper.shouldShowDialog(context)) }
    if (showBatteryDialog.value) {
        BatteryOptimizationDialog(onDismiss = { showBatteryDialog.value = false })
    }
}

/** 播放页内容：无子页面时显示沉浸播放页，否则显示对应子页面。 */
@Composable
private fun PlayPage(
    visible: Boolean,
    playSubScreen: SubScreen?,
    libraryInitialTab: Int,
    playViewModel: PlayViewModel,
    onOpenSubScreen: (SubScreen?) -> Unit,
    onSetLibraryTab: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onBackFromSettings: () -> Unit,
    onBackFromListenStats: () -> Unit,
    onSearch: (String) -> Unit
) {
    val context = LocalContext.current
    val playbackMode by playViewModel.playbackMode.collectAsStateWithLifecycle()
    val mode = PlaybackMode.entries.getOrElse(playbackMode) { PlaybackMode.ASMR }
    val musicPlayStyle by playViewModel.musicPlayStyle.collectAsStateWithLifecycle()
    val toggleMusicStyle: () -> Unit = {
        val next = if (musicPlayStyle == 1) 0 else 1
        playViewModel.setMusicPlayStyle(next)
    }

    // MUSIC 悬浮控制条入场动画：只在首次进入 MUSIC 播放页时播一次，
    // 子页（歌单/曲库）返回与 ASMR↔MUSIC 模式切换不重播（评审 finding #1）。
    // 标志提升到 PlayPage，其组合在子页/模式切换时均存活。
    var musicControlsEntered by remember { mutableStateOf(false) }

    var lyricsOpen by remember { mutableStateOf(false) }
    val awakePage = when {
        mode == PlaybackMode.ASMR -> AwakePage.ASMR
        musicPlayStyle != 1 -> AwakePage.IMMERSIVE
        lyricsOpen -> AwakePage.LYRICS
        else -> AwakePage.MUSIC
    }
    KeepScreenOn(visible && playSubScreen == null && awakePage.enabled(LocalStudio.current.awakePages))

    val animated = Ios && !LowMotion
    IosPageStack(playSubScreen, ::screenDepth, previous = parentOf(playSubScreen),
        pop = when (playSubScreen) {
            SubScreen.Settings -> onBackFromSettings
            SubScreen.ListenStats -> onBackFromListenStats
            SubScreen.MusicSources, SubScreen.History -> ({ onOpenSubScreen(SubScreen.Settings) })
            else -> null
        }
    ) { destination ->
    when (destination) {
        null -> {
            // 沉浸式播放页始终深色（暗色壁纸 + 浅色文字），不随全局浅色/深色主题切换
            CompositionLocalProvider(LocalAppColors provides (if (Styled) LocalThemeColors.current else DarkAppColors)) {
                val navigateToPlaylist = { onOpenSubScreen(SubScreen.Playlist) }
                val navigateToLibrary = { tabIndex: Int ->
                    onSetLibraryTab(tabIndex)
                    onOpenSubScreen(SubScreen.Library)
                }
                val navigateToBackground = { onOpenSubScreen(SubScreen.BackgroundGallery) }
                val navigateToSlideshow = { onOpenSubScreen(SubScreen.Slideshow) }
                val navigateToTriggerPad = { onOpenSubScreen(SubScreen.TriggerPad) }
                val navigateToSleepJournal = { onOpenSubScreen(SubScreen.SleepJournal) }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Keep the outgoing background opaque until the new one covers it.
                    val duration=if (LowMotion) 0 else if (animated) 255 else 185
                    AnimatedContent(targetState=mode,label="play_mode",transitionSpec={
                            val dir = if (targetState == PlaybackMode.MUSIC) 1 else -1
                            if (animated) (fadeIn(tween(210)) +
                                slideInHorizontally(tween(duration)) { dir * it / 12 } +
                                scaleIn(tween(duration), initialScale = 1.025f)) togetherWith
                                (slideOutHorizontally(tween(duration)) { -dir * it / 18 } +
                                    fadeOut(tween(duration), targetAlpha = .94f))
                            else fadeIn(tween(duration)) togetherWith fadeOut(tween(duration),targetAlpha=1f)
                        }) { currentMode ->
                        if (currentMode == PlaybackMode.ASMR) {
                            // ASMR 模式：经典播放页（环境音/白噪音/催眠/双耳节拍，无歌词无工具箱）
                            PlayScreen(
                                pageVisible = visible && playSubScreen == null && mode==PlaybackMode.ASMR,
                                onIosToggle = { playViewModel.setPlaybackMode(PlaybackMode.MUSIC.ordinal) },
                                onNavigateToPlaylist = navigateToPlaylist,
                                onNavigateToLibrary = navigateToLibrary,
                                onNavigateToBackground = navigateToBackground,
                                onNavigateToSettings = onOpenSettings,
                                onNavigateToSlideshow = navigateToSlideshow,
                                onNavigateToTriggerPad = navigateToTriggerPad,
                                onNavigateToSleepJournal = navigateToSleepJournal
                            )
                        } else {
                            // MUSIC 模式：沉浸/正常两种风格淡入淡出切换
                            AnimatedContent(targetState=musicPlayStyle,label="music_style",transitionSpec={
                            fadeIn(tween(duration)) togetherWith fadeOut(tween(duration),targetAlpha=1f)
                        }) { style ->
                                if (style == 1) {
                                    // 正常模式：封面 + 滚动歌词 + 控制组件
                                    MusicNormalScreen(
                                        pageVisible = visible && playSubScreen == null && mode == PlaybackMode.MUSIC && musicPlayStyle==1,
                                        onLyricsVisible = { lyricsOpen = it },
                                        onToggleMode = {
                                            val next = (PlaybackMode.MUSIC.ordinal + 1) % PlaybackMode.entries.size
                                            playViewModel.setPlaybackMode(next)
                                        },
                                        onToggleMusicStyle = toggleMusicStyle,
                                        onNavigateToBackground = navigateToBackground,
                                        onNavigateToLibrary = navigateToLibrary,
                                        onNavigateToPlaylist = navigateToPlaylist,
                                        onNavigateToSlideshow = navigateToSlideshow,
                                        onNavigateToTriggerPad = navigateToTriggerPad,
                                        onNavigateToSleepJournal = navigateToSleepJournal,
                                        onNavigateToSettings = onOpenSettings,
                                        onSearch = onSearch
                                    )
                                } else {
                                    // 沉浸模式：Folia 沉浸式播放页（双色调封面/可视化/居中歌词/悬浮控制）
                                    CompositionLocalProvider(LocalDialogAwake provides
                                        (visible && musicPlayStyle != 1 && AwakePage.IMMERSIVE.enabled(LocalStudio.current.awakePages))) {
                                        MusicPlayScreen(
                                            pageVisible = visible && playSubScreen == null && mode == PlaybackMode.MUSIC && musicPlayStyle != 1,
                                            onNavigateToPlaylist = navigateToPlaylist,
                                            onNavigateToLibrary = navigateToLibrary,
                                            onNavigateToBackground = navigateToBackground,
                                            onNavigateToSettings = onOpenSettings,
                                            onNavigateToSlideshow = navigateToSlideshow,
                                            onNavigateToTriggerPad = navigateToTriggerPad,
                                            onNavigateToSleepJournal = navigateToSleepJournal,
                                            onToggleMode = {
                                                val next = (PlaybackMode.MUSIC.ordinal + 1) % PlaybackMode.entries.size
                                                playViewModel.setPlaybackMode(next)
                                            },
                                            onToggleMusicStyle = toggleMusicStyle,
                                            controlsEntered = musicControlsEntered,
                                            onControlsEntered = { musicControlsEntered = true }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // 左上角模式切换按钮：仅 ASMR 时由播放页统一叠加（常显）；
                    // MUSIC 由 MusicPlayScreen 自绘「2 秒淡出」版，不在此叠加。
                    if (!Ios && mode == PlaybackMode.ASMR) {
                        ModeToggleButton(
                            mode = mode,
                            onToggle = {
                                val next = (mode.ordinal + 1) % PlaybackMode.entries.size
                                playViewModel.setPlaybackMode(next)
                            },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .statusBarsPadding()
                                .padding(top = 6.dp, start = 16.dp)
                        )
                    }

                    // 小游戏浮层：渲染在最上层，覆盖左上角模式切换按钮，避免游戏时露出按钮。
                    val activeGame by playViewModel.activeGame.collectAsStateWithLifecycle()
                    activeGame?.let { game ->
                        MiniGameOverlay(game = game, onClose = { playViewModel.setActiveGame(null) })
                    }
                }
            }
        }

        SubScreen.Playlist -> {
            val playUiState by playViewModel.uiState.collectAsStateWithLifecycle()
            val audio = playUiState.playerState.currentAudio
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    PlaylistScreen(
                        onBack = { onOpenSubScreen(null) },
                        onPlayAudio = { audio, queue -> playViewModel.playInQueue(audio, queue) },
                        onPlayAll = { audios -> playViewModel.playPlaylist(audios) }
                    )
                }
                if (audio != null) {
                    MiniPlayer(
                        title = audio.title,
                        isPlaying = playUiState.playerState.isPlaying,
                        progress = if (playUiState.playerState.durationMs > 0)
                            playUiState.playerState.progressMs.toFloat() / playUiState.playerState.durationMs
                        else 0f,
                        onPlayPause = { playViewModel.togglePlayPause() },
                        onClick = { onOpenSubScreen(null) }
                    )
                }
            }
        }

        SubScreen.Library -> {
            val progress = playViewModel.uiState.collectAsStateWithLifecycle()
            val audio by remember(progress) { androidx.compose.runtime.derivedStateOf { progress.value.playerState.currentAudio } }
            LibraryScreen(
                onBack = { onOpenSubScreen(null) },
                onPlayAudio = { a -> playViewModel.play(a) },
                currentPlayingAudioId = audio?.id,
                initialTabIndex = libraryInitialTab,
                onSetBackground = { a ->
                    playViewModel.setBackgroundAudio(a.filePath)
                    Toast.makeText(context, context.getString(R.string.nav_set_ambient, a.title), Toast.LENGTH_SHORT).show()
                }
            )
        }

        SubScreen.BackgroundGallery -> {
            val playUiState by playViewModel.uiState.collectAsStateWithLifecycle()
            val audio = playUiState.playerState.currentAudio
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    BackgroundGalleryScreen(onBack = { onOpenSubScreen(null) })
                }
                if (audio != null) {
                    MiniPlayer(
                        title = audio.title,
                        isPlaying = playUiState.playerState.isPlaying,
                        progress = if (playUiState.playerState.durationMs > 0)
                            playUiState.playerState.progressMs.toFloat() / playUiState.playerState.durationMs
                        else 0f,
                        onPlayPause = { playViewModel.togglePlayPause() },
                        onClick = { onOpenSubScreen(null) }
                    )
                }
            }
        }

        SubScreen.TriggerPad -> {
            val playUiState by playViewModel.uiState.collectAsStateWithLifecycle()
            val audio = playUiState.playerState.currentAudio
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    TriggerPadScreen(onBack = { onOpenSubScreen(null) })
                }
                if (audio != null) {
                    MiniPlayer(
                        title = audio.title,
                        isPlaying = playUiState.playerState.isPlaying,
                        progress = if (playUiState.playerState.durationMs > 0)
                            playUiState.playerState.progressMs.toFloat() / playUiState.playerState.durationMs
                        else 0f,
                        onPlayPause = { playViewModel.togglePlayPause() },
                        onClick = { onOpenSubScreen(null) }
                    )
                }
            }
        }

        SubScreen.SleepJournal -> {
            val playUiState by playViewModel.uiState.collectAsStateWithLifecycle()
            val player = playUiState.playerState
            val track = player.currentAudio
            val compact = remember { mutableStateOf(false) }
            val scroll = rememberPlayerScroll(compact)
            Box(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalFloatingPlayer provides (track != null)) {
                    SleepJournalScreen(onBack = { onOpenSubScreen(null) },
                        modifier = if (track != null) Modifier.nestedScroll(scroll) else Modifier)
                }
                if (track != null) DiscoveryPlayer(
                    track, playUiState.displayTitle, player.isPlaying,
                    player.progressMs.toFloat() / player.durationMs.coerceAtLeast(1),
                    compact, { playViewModel.togglePlayPause() }, { playViewModel.next() }, { onOpenSubScreen(null) }
                )
            }
        }

        SubScreen.Slideshow -> ImageSlideshowContent(onBack = { onOpenSubScreen(null) })

        SubScreen.Settings -> SettingsScreen(
            onBack = onBackFromSettings,
            onNavigateToHistory = { onOpenSubScreen(SubScreen.History) },
            onNavigateToMusicSources = { onOpenSubScreen(SubScreen.MusicSources) }
        )

        SubScreen.MusicSources -> MusicSourceSettingsScreen(
            onBack = { onOpenSubScreen(SubScreen.Settings) }
        )

        SubScreen.History -> HistoryScreen(
            onBack = { onOpenSubScreen(SubScreen.Settings) },
            onPlayAudio = { audio, queue -> playViewModel.playInQueue(audio, queue) }
        )

        SubScreen.ListenStats -> ListenStatsScreen(
            onBack = onBackFromListenStats
        )
    }
    }
}

private fun parentOf(screen: SubScreen?) = when (screen) {
    SubScreen.History, SubScreen.MusicSources -> SubScreen.Settings
    else -> null
}

private fun screenDepth(screen: SubScreen?) = when (screen) {
    null -> 0
    SubScreen.History, SubScreen.MusicSources -> 2
    else -> 1
}

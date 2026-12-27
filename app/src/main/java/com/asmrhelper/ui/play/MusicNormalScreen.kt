package com.asmrhelper.ui.play

import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import com.asmrhelper.player.room
import androidx.compose.material3.MaterialTheme
import com.asmrhelper.ui.studio.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import com.asmrhelper.ui.play.folia.rememberEmbeddedArt
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.*
import com.asmrhelper.ui.components.PearlIcon
import com.asmrhelper.ui.theme.*
import com.asmrhelper.ui.components.AppField as OutlinedTextField
import com.asmrhelper.ui.components.AppSlider as Slider
import com.asmrhelper.ui.components.TransportGlyph
import com.asmrhelper.ui.components.AppButton as Button
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.asmrhelper.R
import com.asmrhelper.data.local.db.entity.PlayStatEntity
import com.asmrhelper.data.music.isRemoteSong
import com.asmrhelper.domain.model.LoopMode
import com.asmrhelper.domain.model.PlaybackBackgroundMode
import com.asmrhelper.domain.model.PlaybackMode
import com.asmrhelper.domain.model.PlaybackQuality
import com.asmrhelper.player.HeadphonePreset
import com.asmrhelper.player.HeadphonePresets
import com.asmrhelper.player.V3ReverbPreset
import com.asmrhelper.ui.components.FrostedAlertDialog
import com.asmrhelper.ui.components.HeartbeatEcgOverlay
import com.asmrhelper.ui.components.ModeToggleButton
import com.asmrhelper.ui.play.folia.AudioReactiveBackground
import com.asmrhelper.ui.play.folia.rememberCoverPalette
import com.asmrhelper.ui.playlist.PlaylistViewModel
import com.asmrhelper.ui.theme.DarkSurface
import com.asmrhelper.ui.theme.DarkSurfaceVariant
import com.asmrhelper.ui.theme.FrostedSurface
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.Radius
import com.asmrhelper.ui.theme.TextHint
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary
import com.asmrhelper.util.LyricCaptionMode
import com.asmrhelper.util.LyricMode
import com.asmrhelper.util.ShareHelper
import com.asmrhelper.util.WordLyricLine
import com.asmrhelper.util.captionFor
import com.asmrhelper.util.currentLineIndex
import kotlinx.coroutines.launch

/**
 * MUSIC 正常模式播放页。
 *
 * 以 [VerticalPager] 三层纵向滑动组织：
 * - 第 2 页（下滑返回 / 上滑进入）：全屏可拖动滚动歌词；
 * - 第 1 页（默认）：中上封面 + 中下滚动歌词（自动跟随，不可拖动）+ 控制组件；
 * - 第 0 页（下滑进入）：音效器面板（耳机适配 + 混响）+ 切回沉浸 + 歌曲信息 + 歌曲笔记。
 * 左上角保留 ASMR↔MUSIC 模式切换（三页均可见）。
 */
@Composable
fun MusicNormalScreen(
    onLyricsVisible: (Boolean) -> Unit,
    pageVisible: Boolean = true,
    onToggleMode: () -> Unit = {},
    onToggleMusicStyle: () -> Unit = {},
    onNavigateToLibrary: (Int) -> Unit = {},
    onNavigateToPlaylist: () -> Unit = {},
    onNavigateToSlideshow: () -> Unit = {},
    onNavigateToTriggerPad: () -> Unit = {},
    onNavigateToSleepJournal: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToBackground: () -> Unit = {},
    onSearch: (String) -> Unit = {}
) {
    val viewModel: PlayViewModel = hiltViewModel()
    val playlistViewModel: PlaylistViewModel = hiltViewModel()
    val listenTogetherViewModel: ListenTogetherViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lyrics by viewModel.lyrics.collectAsStateWithLifecycle()
    val translatedLyrics by viewModel.translatedLyrics.collectAsStateWithLifecycle()
    val romanizedLyrics by viewModel.romanizedLyrics.collectAsStateWithLifecycle()
    val lyricsFontSize by viewModel.lyricsFontSizeNormal.collectAsStateWithLifecycle()
    val lyricsLineSpacing by viewModel.lyricsLineSpacingNormal.collectAsStateWithLifecycle()
    val lyricsAlignment by viewModel.lyricsAlignment.collectAsStateWithLifecycle()
    val lyricOffsetMs by viewModel.lyricOffsetMs.collectAsStateWithLifecycle()
    val currentFavorite by viewModel.currentFavorite.collectAsStateWithLifecycle()
    val eqCurrentPreset by viewModel.eqCurrentPreset.collectAsStateWithLifecycle()
    val toneScene by viewModel.currentSceneEffect.collectAsStateWithLifecycle()
    val currentV3Reverb by viewModel.currentV3Reverb.collectAsStateWithLifecycle()
    val songNotes by viewModel.songNotes.collectAsStateWithLifecycle()
    val currentPlayStat by viewModel.currentPlayStat.collectAsStateWithLifecycle()
    val listenTogetherState by listenTogetherViewModel.state.collectAsStateWithLifecycle()
    val lyricsMode by viewModel.lyricsMode.collectAsStateWithLifecycle()
    val lyricCaptionMode by viewModel.lyricCaptionMode.collectAsStateWithLifecycle()
    val captionLines = remember(lyrics, lyricCaptionMode, translatedLyrics, romanizedLyrics) {
        com.asmrhelper.util.alignCaptions(lyrics, lyricCaptionMode, translatedLyrics, romanizedLyrics)
    }
    val rawLyricsText by viewModel.rawLyricsText.collectAsStateWithLifecycle()
    val studio = LocalStudio.current
    val look = LocalAppearance.current
    val backgroundMode by viewModel.backgroundMode.collectAsStateWithLifecycle()
    val backgroundContrastMode by viewModel.backgroundContrastMode.collectAsStateWithLifecycle()
    val blurBackgroundImage by viewModel.blurBackgroundImage.collectAsStateWithLifecycle()
    val playbackQuality by viewModel.playbackQuality.collectAsStateWithLifecycle()
    val favoritePulse by viewModel.favoritePulse.collectAsStateWithLifecycle()
    val effectsEnabled by viewModel.ambianceEffectsEnabled.collectAsStateWithLifecycle()
    val visualizerEnabled by viewModel.visualizerEnabled.collectAsStateWithLifecycle()

    val currentAudio = state.playerState.currentAudio
    val context = LocalContext.current
    val coverUrl = currentAudio?.coverUrl
    val coverFilePath = currentAudio?.takeIf { !it.isRemoteSong() }?.filePath
    val progressMs = state.playerState.progressMs
    val durationMs = state.playerState.durationMs
    val lyricProgress = (progressMs + lyricOffsetMs).coerceAtLeast(0L)
    val title = state.displayTitle.ifEmpty { stringResource(R.string.play_not_playing) }

    // 歌曲笔记键：优先远程 sourceSongId，其次本地 id
    val songKey = currentAudio?.let {
        it.sourceSongId?.takeIf { s -> s.isNotBlank() } ?: it.id.toString()
    }

    val swipeLyrics = studio.lyricsEntry != "tap"
    var coverOpened by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(initialPage = 1) { if (swipeLyrics) 3 else 2 }
    val quiet = LowMotion
    val scope = rememberCoroutineScope()
    val form = look.motion["cover_form"]
    val model = coverUrl?.takeIf { it.isNotBlank() } ?: rememberEmbeddedArt(coverFilePath)
    val palette = com.asmrhelper.ui.play.folia.rememberPlaybackColors(model, backgroundContrastMode)
    val reveal by animateFloatAsState(if(coverOpened) 1f else 0f,
        androidx.compose.animation.core.tween(if(quiet)0 else 395), label="lyricsReveal")
    val backToDefault: () -> Unit = {
        if (coverOpened) coverOpened=false
        else scope.launch {
            if (quiet) pagerState.scrollToPage(1) else pagerState.animateScrollToPage(1)
        }
    }
    androidx.activity.compose.BackHandler(pagerState.currentPage != 1 || coverOpened,backToDefault)
    val lyricPage = pagerState.currentPage == 2 || coverOpened
    androidx.compose.runtime.DisposableEffect(lyricPage) {
        onLyricsVisible(lyricPage)
        onDispose { onLyricsVisible(false) }
    }
    val layer = look.motion["music_layer"]
    val linked = form==2 && look.spectrumStyle in listOf(2,6) && layer==0
    val showMeter = visualizerEnabled && layer!=3 && (layer!=2 || lyricPage)
    var showMenuDialog by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showSongInfoDialog by remember { mutableStateOf(false) }
    var showLyricOffsetDialog by remember { mutableStateOf(false) }
    var showLyricCaptionDialog by remember { mutableStateOf(false) }
    var showBackgroundDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showLyricsEditDialog by remember { mutableStateOf(false) }
    var showSongNoteDialog by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showToolboxDialog by remember { mutableStateOf(false) }
    var showSliceDialog by remember { mutableStateOf(false) }
    var showEffectsDialog by remember { mutableStateOf(false) }
    var showBinauralDialog by remember { mutableStateOf(false) }
    var showNoiseDialog by remember { mutableStateOf(false) }
    var showAmbientDialog by remember { mutableStateOf(false) }
    var showListenTogetherDialog by remember { mutableStateOf(false) }

    val flowing = Ios && look.musicBase && look.glass.background > 0
    val custom = flowing || !Styled || !look.musicBase
    val darkBackdrop = flowing || custom && musicBackdropDark(backgroundMode, state.backgroundImagePath)
    val playerColors = if (custom) LocalAppColors.current.forBackdrop(darkBackdrop) else LocalAppColors.current
    PlayerBars(pageVisible,playerColors.textPrimary)
    val playerAccent = if (flowing) Color.White else if (custom) Style.selectedPlaybackAccent(darkBackdrop) else LocalAccentColor.current
    PlayerLens(
        modifier = Modifier
            .pureGesture().fillMaxSize()
            .background(DarkSurface)
    ) {
        // 磨砂封面背景提升到页面容器层，让上滑/下滑面板（歌词页、音效页）也共享磨砂背景，
        // 而非露出纯色底。背景跟随「背景」菜单所选模式（含自定义图片）。
        AudioReactiveBackground(
            coverUrl = coverUrl,
            visualSource = viewModel,
            mode = backgroundMode,
            contrastMode = backgroundContrastMode,
            coverFilePath = null,
            existingArt = model,
            palette = palette,
            normalPlayer = true,
            motionActive = pageVisible && state.playerState.isPlaying,
            customImagePath = state.backgroundImagePath,
            blurCustomImage = blurBackgroundImage,
            visualizerEnabled = showMeter && (lyricPage || (!linked && form!=1)),
            lyricLayer = lyricPage,
            modifier = Modifier.fillMaxSize().lensSource()
        )
        // 收藏歌曲时闪过的心率图心跳指示符（播放界面特效）
        HeartbeatEcgOverlay(
            trigger = favoritePulse,
            enabled = effectsEnabled,
            color = LocalAccentColor.current,
            modifier = Modifier.fillMaxSize()
        )
        val lyricContent: @Composable () -> Unit = {
            FullScreenLyrics(
                        lines = lyrics,
                        captionLines = captionLines,
                        progressMs = lyricProgress,
                        offsetMs = lyricOffsetMs.toLong(),
                        fontSize = lyricsFontSize,
                        lineSpacing = lyricsLineSpacing,
                        alignment = lyricsAlignment,
                        isPlaying = state.playerState.isPlaying,
                        progress = if (durationMs > 0) progressMs.toFloat() / durationMs else 0f,
                        durationMs = durationMs,
                        isFavorite = currentFavorite,
                        loopMode = state.playerState.loopMode,
                        onPlayPause = { viewModel.togglePlayPause() },
                        onPrevious = { viewModel.previous() },
                        onNext = { viewModel.next() },
                        onSeek = { viewModel.seekTo(it) },
                        onToggleFavorite = { viewModel.toggleFavorite() },
                        onCycleLoopMode = { viewModel.cycleLoopMode() },
                        onMenu = { showMenuDialog = true },
                        onQueue = { showQueueDialog = true },
                        onBack = backToDefault
                    )
        }
        VerticalPager(state = pagerState, userScrollEnabled = !coverOpened, modifier = Modifier.fillMaxSize()
            .graphicsLayer { alpha = 1f-reveal; scaleX=1f+.13f*reveal; scaleY=scaleX }) { page ->
            CompositionLocalProvider(
                LocalAppColors provides playerColors,
                LocalAccentColor provides playerAccent,
                LocalCoverPlayer provides viewModel
            ) {
                when (page) {
                    2 -> lyricContent()
                    1 -> NormalModeContent(
                        spectrum = if (showMeter && !lyricPage && (linked || form==1)) viewModel else null,
                        artwork = model,
                        edition = remember(currentAudio?.artist, currentAudio?.album) {
                            CoverEdition.match(currentAudio?.artist.orEmpty(), currentAudio?.album.orEmpty())
                        }.takeIf { look.motion["cover_light"] == 1 },
                        lightActive = state.playerState.isPlaying && !lyricPage && pagerState.currentPage == 1 &&
                            !showBackgroundDialog && !showMenuDialog && !showQueueDialog,
                        palette = palette,
                        openLyrics = if (studio.lyricsEntry == "swipe") null else ({ coverOpened = true }),
                        title = title,
                        artist = currentAudio?.artist,
                        coverUrl = coverUrl,
                        coverTitle = currentAudio?.title,
                        lines = lyrics,
                        captionLines = captionLines,
                        progressMs = lyricProgress,
                        lyricsFontSize = lyricsFontSize,
                        lyricsLineSpacing = lyricsLineSpacing,
                        lyricsAlignment = lyricsAlignment,
                        isPlaying = state.playerState.isPlaying,
                        progress = if (durationMs > 0) progressMs.toFloat() / durationMs else 0f,
                        durationMs = durationMs,
                        isFavorite = currentFavorite,
                        loopMode = state.playerState.loopMode,
                        onPlayPause = { viewModel.togglePlayPause() },
                        onPrevious = { viewModel.previous() },
                        onNext = { viewModel.next() },
                        onSeek = { viewModel.seekTo(it) },
                        onToggleFavorite = { viewModel.toggleFavorite() },
                        onCycleLoopMode = { viewModel.cycleLoopMode() },
                        onMenu = { showMenuDialog = true },
                        onQueue = { showQueueDialog = true }
                    )
                    0 -> EqualizerPanel(
                        audio = currentAudio,
                        eqCurrentPreset = eqCurrentPreset,
                        currentV3Reverb = currentV3Reverb,
                        viewModel = viewModel,
                        sceneRoom = toneScene.room(),
                        playStat = currentPlayStat,
                        savedNote = songKey?.let { songNotes[it] } ?: "",
                        onApplyHeadphonePreset = { viewModel.applyEqPreset(it.toEqPreset()) },
                        onResetEq = { viewModel.resetEq() },
                        onApplyV3Reverb = { viewModel.applyV3Reverb(it) },
                        onOpenSongNote = { showSongNoteDialog = true },
                        onToggleMusicStyle = onToggleMusicStyle,
                        onSearch = onSearch,
                        onBack = backToDefault
                    )
                }
            }
        }



        if(reveal>0f) CompositionLocalProvider(LocalAppColors provides playerColors,LocalAccentColor provides playerAccent) {
            Box(Modifier.fillMaxSize().revealCover(reveal,if(form==1).24f else .32f)) { lyricContent() }
        }
        // 左上角 ASMR↔MUSIC 模式切换（与沉浸模式同源，三页常显）
        CompositionLocalProvider(LocalAppColors provides (if (Ios) playerColors else LocalAppColors.current)) {
        ModeToggleButton(
            mode = PlaybackMode.MUSIC,
            onToggle = onToggleMode,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(top = 6.dp, start = 16.dp)
        )

        // 一起听与其他播放功能共用更多菜单。
        if (Styled) PearlIcon(Icons.Filled.MoreHoriz, stringResource(R.string.menu_title), { showMenuDialog = true },
            Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 6.dp, end = 14.dp))
        }

    }

    // ── 更多菜单（与沉浸模式一致 + 写歌评）─────────────────
    if (showMenuDialog) {
        FrostedAlertDialog(
            playerMenu = true,
            sheet = true,
            onDismissRequest = { showMenuDialog = false },
            title = { Text(title, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(
                    modifier = if (Ios) Modifier else Modifier.height(520.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (Styled || studio.musicOrder.isNotEmpty()) MusicShortcuts(
                        timer = { showMenuDialog = false; showTimerDialog = true },
                        quality = { showMenuDialog = false; showQualityDialog = true },
                        effects = { showMenuDialog = false; showEffectsDialog = true },
                        toolbox = { showMenuDialog = false; showToolboxDialog = true },
                        info = { showMenuDialog = false; showSongInfoDialog = true },
                        share = { showMenuDialog = false; currentAudio?.let { ShareHelper.share(context, it) } }
                    )
                    MenuRow(stringResource(R.string.listen_together_title),
                        if (listenTogetherState.inRoom) stringResource(R.string.room_active) else "", Icons.Filled.Group) {
                        showMenuDialog = false
                        showListenTogetherDialog = true
                    }
                    Entry(Panel.CLIP) { showMenuDialog = false }
                    Entry(Panel.PURE) { showMenuDialog = false }
                    Entry(Panel.BACKDROP) { showMenuDialog = false }
                    Entry(Panel.LAYOUT) { studio.layoutMusic = true; showMenuDialog = false }
                    if ((!Styled && studio.musicOrder.isEmpty()) || !musicVisible(studio,0)) MenuRow(stringResource(R.string.menu_timer), "", Icons.Filled.Timer) { showMenuDialog = false; showTimerDialog = true }
                    if (!musicVisible(studio,5)) MenuRow(stringResource(R.string.menu_song_info), "", Icons.Filled.Info) { showMenuDialog = false; showSongInfoDialog = true }
                    if ((!Styled && studio.musicOrder.isEmpty()) || !musicVisible(studio,3)) MenuRow(stringResource(R.string.menu_share), "", Icons.Filled.Share) {
                        showMenuDialog = false
                        currentAudio?.let { ShareHelper.share(context, it) }
                    }
                    MenuRow(stringResource(R.string.menu_lyric_offset), "", Icons.Filled.Schedule) { showMenuDialog = false; showLyricOffsetDialog = true }
                    MenuRow(
                        stringResource(R.string.lyric_caption_title),
                        stringResource(
                            when (lyricCaptionMode) {
                                LyricCaptionMode.TRANSLATION -> R.string.lyric_caption_translation
                                LyricCaptionMode.ROMANIZATION -> R.string.lyric_caption_romanization
                                LyricCaptionMode.BOTH -> R.string.lyric_caption_both
                                LyricCaptionMode.OFF -> R.string.lyric_caption_off
                            }
                        ),
                        Icons.Filled.Subtitles
                    ) { showMenuDialog = false; showLyricCaptionDialog = true }
                    MenuRow(
                        stringResource(R.string.lyric_mode),
                        stringResource(if (lyricsMode == LyricMode.SCROLL) R.string.lyric_mode_scroll else R.string.lyric_mode_jump),
                        Icons.AutoMirrored.Filled.Notes
                    ) {
                        viewModel.setLyricsMode(if (lyricsMode == LyricMode.SCROLL) LyricMode.JUMP else LyricMode.SCROLL)
                    }
                    MenuRow(stringResource(R.string.menu_queue), "", Icons.AutoMirrored.Filled.QueueMusic) { showMenuDialog = false; showQueueDialog = true }
                    MenuRow(stringResource(R.string.menu_background), "", Icons.Filled.Image) { showMenuDialog = false; showBackgroundDialog = true }
                    if ((!Styled && studio.musicOrder.isEmpty()) || !musicVisible(studio,1)) MenuRow(stringResource(R.string.menu_quality), "", Icons.Filled.HighQuality) { showMenuDialog = false; showQualityDialog = true }
                    MenuRow(stringResource(R.string.menu_lyrics_edit), "", Icons.Filled.Edit) { showMenuDialog = false; showLyricsEditDialog = true }
                    MenuRow(stringResource(R.string.menu_song_note), "", Icons.Filled.RateReview) { showMenuDialog = false; showSongNoteDialog = true }
                    if (currentAudio?.isRemoteSong() != true) {
                        MenuRow(stringResource(R.string.menu_playlist), "", Icons.AutoMirrored.Filled.PlaylistPlay) { showMenuDialog = false; showPlaylistDialog = true }
                    }
                    if (!musicVisible(studio,4)) MenuRow(stringResource(R.string.menu_toolbox), "", Icons.Filled.Build) { showMenuDialog = false; showToolboxDialog = true }
                    if ((!Styled && studio.musicOrder.isEmpty()) || !musicVisible(studio,2)) MenuRow(stringResource(R.string.menu_effects), "", Icons.Filled.GraphicEq) { showMenuDialog = false; showEffectsDialog = true }
                    MenuRow(stringResource(R.string.menu_slice), "", Icons.Filled.ContentCut) { showMenuDialog = false; showSliceDialog = true }
                    if (Styled) {
                        MenuRow(stringResource(R.string.library_title), "", Icons.Filled.LibraryMusic) { showMenuDialog = false; onNavigateToLibrary(0) }
                        MenuRow(stringResource(R.string.play_menu_playlist), "", Icons.AutoMirrored.Filled.QueueMusic) { showMenuDialog = false; onNavigateToPlaylist() }
                        MenuRow(stringResource(R.string.play_menu_images), "", Icons.Filled.Slideshow) { showMenuDialog = false; onNavigateToSlideshow() }
                        MenuRow(stringResource(R.string.play_menu_background), "", Icons.Filled.Image) { showMenuDialog = false; onNavigateToBackground() }
                        MenuRow(stringResource(R.string.play_menu_trigger_pad), "", Icons.Filled.GraphicEq) { showMenuDialog = false; onNavigateToTriggerPad() }
                        MenuRow(stringResource(R.string.play_menu_sleep_journal), "", Icons.Filled.Bedtime) { showMenuDialog = false; onNavigateToSleepJournal() }
                        if (!Ios) MenuRow(stringResource(R.string.settings_title), "", Icons.Filled.Settings) { showMenuDialog = false; onNavigateToSettings() }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMenuDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 播放队列 ───────────────────────────────────────
    if (showQueueDialog) {
        val playlist = state.playerState.playlist
        val currentIndex = state.playerState.playlistIndex
        FrostedAlertDialog(
            sheet = true,
            onDismissRequest = { showQueueDialog = false },
            title = { Text(stringResource(R.string.menu_queue), color = TextPrimary) },
            text = {
                val list = androidx.compose.foundation.lazy.rememberLazyListState(
                    initialFirstVisibleItemIndex = (currentIndex - 2).coerceAtLeast(0)
                )
                androidx.compose.foundation.lazy.LazyColumn(Modifier.height(360.dp), state = list) {
                    if (playlist.isEmpty()) item {
                        Text(stringResource(R.string.queue_empty), color = TextHint, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
                    }
                    items(playlist.size) { index ->
                        val audio = playlist[index]
                        val isCurrent = index == currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.playInQueue(playlist[index], playlist) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isCurrent) "▶ ${audio.title}" else audio.title,
                                color = if (isCurrent) LocalAccentColor.current else TextPrimary,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            audio.artist.takeIf { it.isNotBlank() }?.let {
                                Text(it, color = TextHint, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                        HorizontalDivider(color = DarkSurfaceVariant.copy(alpha = 0.3f))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showQueueDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 定时 ───────────────────────────────────────────
    if (showTimerDialog) {
        var minutes by remember { androidx.compose.runtime.mutableIntStateOf(30) }
        FrostedAlertDialog(
            sheet = true, scroll = true,
            onDismissRequest = { showTimerDialog = false },
            title = { Text(stringResource(R.string.play_sleep_timer), color = TextPrimary) },
            text = {
                Column {
                    Text(androidx.compose.ui.res.pluralStringResource(R.plurals.play_timer_stop_after, minutes, minutes), color = TextSecondary, fontSize = 14.sp)
                    Slider(
                        value = minutes.toFloat(),
                        onValueChange = { minutes = it.toInt() },
                        valueRange = 5f..120f,
                        steps = 22,
                        colors = SliderDefaults.colors(thumbColor = LocalAccentColor.current, activeTrackColor = LocalAccentColor.current)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.setTimerSeconds(minutes * 60); showTimerDialog = false }) {
                    Text(stringResource(R.string.common_start), color = LocalAccentColor.current)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelTimer(); showTimerDialog = false }) {
                    Text(stringResource(R.string.play_cancel_timer), color = TextSecondary)
                }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 歌曲信息 ───────────────────────────────────────
    if (showSongInfoDialog) {
        val audio = currentAudio
        val publishTime = audio?.publishTime ?: 0L
        val sourceText = when (audio?.sourceId) {
            "netease" -> stringResource(R.string.source_netease)
            "qq" -> stringResource(R.string.source_qq)
            "kugou" -> stringResource(R.string.source_kugou)
            else -> stringResource(R.string.song_info_source_local)
        }
        FrostedAlertDialog(
            scroll = true,
            onDismissRequest = { showSongInfoDialog = false },
            title = { Text(stringResource(R.string.song_info_title), color = TextPrimary) },
            text = {
                Column {
                    SongInfoCoverRow(coverUrl = audio?.coverUrl, title = audio?.title)
                    ClickableSongInfoRow(
                        label = stringResource(R.string.song_info_artist),
                        value = audio?.artist?.takeIf { it.isNotBlank() } ?: stringResource(R.string.common_unknown),
                        onClick = audio?.artist?.takeIf { it.isNotBlank() }?.let { artist ->
                            { showSongInfoDialog = false; onSearch(artist) }
                        }
                    )
                    ClickableSongInfoRow(
                        label = stringResource(R.string.song_info_album),
                        value = audio?.album?.takeIf { it.isNotBlank() } ?: stringResource(R.string.common_unknown),
                        onClick = audio?.album?.takeIf { it.isNotBlank() }?.let { album ->
                            { showSongInfoDialog = false; onSearch(album) }
                        }
                    )
                    SongInfoRow(stringResource(R.string.song_info_source), sourceText)
                    if (audio != null) VideoLinkRow(audio, viewModel)
                    SongInfoRow(stringResource(R.string.song_info_publish), if (publishTime > 0L) formatDate(publishTime) else stringResource(R.string.common_unknown))
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSongInfoDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 歌词偏移 ───────────────────────────────────────
    if (showLyricOffsetDialog) {
        FrostedAlertDialog(
            sheet = true, scroll = true,
            onDismissRequest = { showLyricOffsetDialog = false },
            title = { Text(stringResource(R.string.lyric_offset_title), color = TextPrimary) },
            text = {
                Column {
                    Text(stringResource(R.string.lyric_offset_value, lyricOffsetMs), color = TextSecondary, fontSize = 13.sp)
                    Slider(
                        value = lyricOffsetMs.toFloat(),
                        onValueChange = { viewModel.setLyricOffsetMs(it.toInt()) },
                        valueRange = -2000f..2000f,
                        steps = 39,
                        colors = SliderDefaults.colors(thumbColor = LocalAccentColor.current, activeTrackColor = LocalAccentColor.current)
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                Row {
                    TextButton(onClick = { viewModel.setLyricOffsetMs(0); showLyricOffsetDialog = false }) {
                        Text(stringResource(R.string.lyric_offset_reset), color = TextSecondary)
                    }
                    TextButton(onClick = { showLyricOffsetDialog = false }) {
                        Text(stringResource(R.string.common_close), color = TextSecondary)
                    }
                }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 歌词副文本 ─────────────────────────────────────
    if (showLyricCaptionDialog) {
        FrostedAlertDialog(
            sheet = true, scroll = true,
            onDismissRequest = { showLyricCaptionDialog = false },
            title = { Text(stringResource(R.string.lyric_caption_title), color = TextPrimary) },
            text = {
                Column {
                    val options = listOf(
                        LyricCaptionMode.OFF to R.string.lyric_caption_off,
                        LyricCaptionMode.TRANSLATION to R.string.lyric_caption_translation,
                        LyricCaptionMode.ROMANIZATION to R.string.lyric_caption_romanization,
                        LyricCaptionMode.BOTH to R.string.lyric_caption_both
                    )
                    options.forEach { (mode, labelRes) ->
                        val selected = lyricCaptionMode == mode
                        TextButton(onClick = { viewModel.setLyricCaptionMode(mode); showLyricCaptionDialog = false }) {
                            Text(
                                text = if (selected) "▶ ${stringResource(labelRes)}" else stringResource(labelRes),
                                color = if (selected) LocalAccentColor.current else TextSecondary,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showLyricCaptionDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 背景 ───────────────────────────────────────────
    if (showBackgroundDialog) {
        FrostedAlertDialog(
            sheet = true, scroll = true,
            onDismissRequest = { showBackgroundDialog = false },
            title = { Text(stringResource(R.string.menu_background), color = TextPrimary) },
            text = {
                Column {
                    CoverOptions()
                    if (visualizerEnabled) SpectrumEntry(viewModel, Modifier.fillMaxWidth())
                    if (Ios) com.asmrhelper.ui.components.ScenePicker { showBackgroundDialog=false }
                    else if (Styled) TextButton(
                        onClick = { look.musicDefault(true); showBackgroundDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text((if (look.musicBase) "✓  " else "") + stringResource(R.string.ui_base),
                            Modifier.fillMaxWidth(), color = if (look.musicBase) LocalAccentColor.current else TextSecondary)
                    }
                    listOf(
                        PlaybackBackgroundMode.BLURRED_COVER to stringResource(R.string.bg_blurred_cover),
                        PlaybackBackgroundMode.FOLIA_DUOTONE to stringResource(R.string.bg_folia_duotone),
                        PlaybackBackgroundMode.SYSTEM_SOLID to stringResource(R.string.bg_system_solid)
                    ).forEach { (mode, label) ->
                        val selected = !(Styled && look.musicBase) && backgroundMode == mode
                        TextButton(
                            onClick = { look.musicDefault(false); viewModel.setBackgroundMode(mode); showBackgroundDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (selected) "▶ $label" else label,
                                color = if (selected) LocalAccentColor.current else TextSecondary,
                                fontSize = 14.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    // 自定义图片：跳转背景图库上传/选用
                    val customSelected = !(Styled && look.musicBase) && backgroundMode == PlaybackBackgroundMode.CUSTOM_IMAGE
                    TextButton(
                        onClick = {
                            look.musicDefault(false)
                            viewModel.setBackgroundMode(PlaybackBackgroundMode.CUSTOM_IMAGE)
                            showBackgroundDialog = false
                            onNavigateToBackground()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (customSelected) "▶ ${stringResource(R.string.bg_custom_image)}" else stringResource(R.string.bg_custom_image),
                            color = if (customSelected) LocalAccentColor.current else TextSecondary,
                            fontSize = 14.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showBackgroundDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 音质 ───────────────────────────────────────────
    if (showQualityDialog) {
        FrostedAlertDialog(
            sheet = true, scroll = true,
            onDismissRequest = { showQualityDialog = false },
            title = { Text(stringResource(R.string.menu_quality), color = TextPrimary) },
            text = {
                Column {
                    Text(stringResource(R.string.quality_hint), color = TextHint, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    listOf(
                        PlaybackQuality.STANDARD to stringResource(R.string.quality_standard),
                        PlaybackQuality.HIGHER to stringResource(R.string.quality_higher),
                        PlaybackQuality.EXCELLENT to stringResource(R.string.quality_excellent),
                        PlaybackQuality.LOSSLESS to stringResource(R.string.quality_lossless)
                    ).forEach { (quality, label) ->
                        val selected = playbackQuality == quality
                        TextButton(
                            onClick = { viewModel.setPlaybackQuality(quality); showQualityDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (selected) "▶ $label" else label,
                                color = if (selected) LocalAccentColor.current else TextSecondary,
                                fontSize = 14.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showQualityDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 歌词编辑 ───────────────────────────────────────
    if (showLyricsEditDialog) {
        var lyricText by remember(showLyricsEditDialog) { mutableStateOf(rawLyricsText) }
        FrostedAlertDialog(
            scroll = true,
            onDismissRequest = { showLyricsEditDialog = false },
            title = { Text(stringResource(R.string.play_lyrics_title), color = TextPrimary) },
            text = {
                Column {
                    Text(stringResource(R.string.play_lyrics_format_hint), color = TextHint, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = lyricText,
                        onValueChange = { lyricText = it },
                        placeholder = { Text(stringResource(R.string.play_lyrics_example), color = TextHint) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.saveLyrics(lyricText); showLyricsEditDialog = false }) {
                    Text(stringResource(R.string.play_save_lyrics), color = LocalAccentColor.current)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLyricsEditDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 写歌评 ─────────────────────────────────────────
    if (showSongNoteDialog) {
        val key = songKey
        var note by remember(key) { mutableStateOf(key?.let { songNotes[it] } ?: "") }
        FrostedAlertDialog(
            scroll = true,
            onDismissRequest = { showSongNoteDialog = false },
            title = { Text(stringResource(R.string.menu_song_note), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 400) note = it },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Radius.sm),
                        placeholder = { Text(stringResource(R.string.song_note_hint), color = TextHint) },
                        minLines = 4,
                        maxLines = 6,
                        enabled = key != null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = LocalAccentColor.current,
                            unfocusedBorderColor = DarkSurfaceVariant,
                            cursorColor = LocalAccentColor.current
                        )
                    )
                    Text("${note.length}/400", color = TextHint, fontSize = 11.sp, modifier = Modifier.align(Alignment.End))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { key?.let { viewModel.setSongNote(it, note) }; showSongNoteDialog = false },
                    enabled = key != null
                ) { Text(stringResource(R.string.common_save), color = LocalAccentColor.current) }
            },
            dismissButton = {
                TextButton(onClick = { showSongNoteDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 添加到歌单 ─────────────────────────────────────
    if (showPlaylistDialog) {
        val playlists by playlistViewModel.playlists.collectAsStateWithLifecycle()
        val audio = currentAudio
        FrostedAlertDialog(
            sheet = true,
            onDismissRequest = { showPlaylistDialog = false },
            title = { Text(stringResource(R.string.play_add_to_playlist), color = TextPrimary) },
            text = {
                Column(
                    modifier = Modifier
                        .height(260.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (playlists.isEmpty()) {
                        Text(stringResource(R.string.play_no_playlists), color = TextHint, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
                    }
                    playlists.forEach { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    audio?.let { a ->
                                        if (a.isRemoteSong()) playlistViewModel.addRemoteAudioToPlaylist(pl.id, a)
                                        else playlistViewModel.addAudioToPlaylist(pl.id, a.id)
                                    }
                                    showPlaylistDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(pl.name, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        HorizontalDivider(color = DarkSurfaceVariant.copy(alpha = 0.3f))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPlaylistDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 工具箱（与沉浸模式一致）─────────────────────────
    if (showToolboxDialog) {
        MusicToolboxDialog(
            viewModel = viewModel,
            state = state,
            onOpenAmbient = { showToolboxDialog = false; showAmbientDialog = true },
            onOpenBinaural = { showToolboxDialog = false; showBinauralDialog = true },
            onOpenNoise = { showToolboxDialog = false; showNoiseDialog = true },
            onDismiss = { showToolboxDialog = false }
        )
    }

    // ── 音效器（与沉浸模式一致）─────────────────────────
    if (showEffectsDialog) {
        MusicEffectsDialog(viewModel = viewModel, onDismiss = { showEffectsDialog = false })
    }

    // ── 双耳节拍 ──────────────────────────────────────
    if (showBinauralDialog) {
        MusicBinauralDialog(viewModel = viewModel, state = state, onDismiss = { showBinauralDialog = false })
    }

    // ── 噪音生成 ──────────────────────────────────────
    if (showNoiseDialog) {
        MusicNoiseDialog(viewModel = viewModel, state = state, onDismiss = { showNoiseDialog = false })
    }

    // ── 环境音 ────────────────────────────────────────
    if (showAmbientDialog) {
        MusicAmbientDialog(viewModel = viewModel, state = state, onDismiss = { showAmbientDialog = false })
    }

    // ── 切片 ───────────────────────────────────────────
    if (showSliceDialog) {
        val duration = state.playerState.durationMs
        var startMs by remember(duration) { androidx.compose.runtime.mutableFloatStateOf(0f) }
        var endMs by remember(duration) { androidx.compose.runtime.mutableFloatStateOf(duration.toFloat()) }
        FrostedAlertDialog(
            sheet = true, scroll = true,
            onDismissRequest = { showSliceDialog = false },
            title = { Text(stringResource(R.string.play_slice_title), color = TextPrimary) },
            text = {
                Column {
                    Text(stringResource(R.string.play_slice_start, formatTime(startMs.toLong())), color = TextSecondary, fontSize = 13.sp)
                    Slider(
                        value = startMs,
                        onValueChange = { startMs = it.coerceAtMost(endMs) },
                        valueRange = 0f..(duration.takeIf { it > 0 } ?: 1L).toFloat(),
                        colors = SliderDefaults.colors(thumbColor = LocalAccentColor.current, activeTrackColor = LocalAccentColor.current)
                    )
                    Text(stringResource(R.string.play_slice_end, formatTime(endMs.toLong())), color = TextSecondary, fontSize = 13.sp)
                    Slider(
                        value = endMs,
                        onValueChange = { endMs = it.coerceAtLeast(startMs) },
                        valueRange = 0f..(duration.takeIf { it > 0 } ?: 1L).toFloat(),
                        colors = SliderDefaults.colors(thumbColor = LocalAccentColor.current, activeTrackColor = LocalAccentColor.current)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.setSlice(startMs.toLong(), endMs.toLong()); showSliceDialog = false }) {
                    Text(stringResource(R.string.play_slice_start_action), color = LocalAccentColor.current)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearSlice(); showSliceDialog = false }) {
                    Text(stringResource(R.string.play_clear), color = TextSecondary)
                }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 一起听 ─────────────────────────────────────────
    if (showListenTogetherDialog) {
        ListenTogetherDialog(
            viewModel = listenTogetherViewModel,
            onDismiss = { showListenTogetherDialog = false }
        )
    }
}

/** 第 2 页：全屏可拖动滚动歌词 + 底部控制栏（与默认页一致），点击歌词行跳转到该句。 */
@Composable
private fun FullScreenLyrics(
    offsetMs: Long,
    lines: List<WordLyricLine>,
    captionLines: List<WordLyricLine>,
    progressMs: Long,
    fontSize: Int,
    lineSpacing: Float,
    alignment: Int,
    isPlaying: Boolean,
    progress: Float,
    durationMs: Long,
    isFavorite: Boolean,
    loopMode: LoopMode,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onCycleLoopMode: () -> Unit,
    onMenu: () -> Unit,
    onQueue: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        ScrollingLyrics(
            lines = lines,
            captionLines = captionLines,
            progressMs = progressMs,
            fontSize = fontSize,
            lineSpacing = lineSpacing,
            alignment = alignment,
            draggable = true,
            onLineClick = { onSeek(lyricSeekMs(it, offsetMs)) },
            onExit = onBack,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 170.dp)
        )
        // 底部控制栏（与默认页一致，叠加渐隐遮罩保证可读）
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, if(Ios) DarkSurface.copy(.24f) else DarkSurface)))
        ) {
            NormalControls(
                isPlaying = isPlaying,
                progress = progress,
                durationMs = durationMs,
                isFavorite = isFavorite,
                loopMode = loopMode,
                onPlayPause = onPlayPause,
                onPrevious = onPrevious,
                onNext = onNext,
                onSeek = onSeek,
                onToggleFavorite = onToggleFavorite,
                onCycleLoopMode = onCycleLoopMode,
                onMenu = onMenu,
                onQueue = onQueue,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 24.dp, bottom = 16.dp)
            )
        }
    }
}

/** 第 1 页：默认正常模式（封面 + 自动居中滚动歌词 + 控制组件）。 */
@Composable
private fun NormalModeContent(
    spectrum: PlayViewModel?,
    palette: Pair<Color, Color>,
    artwork: Any?,
    edition: CoverEdition?,
    lightActive: Boolean,
    openLyrics: (() -> Unit)?,
    title: String,
    artist: String?,
    coverUrl: String?,
    coverTitle: String?,
    lines: List<WordLyricLine>,
    captionLines: List<WordLyricLine>,
    progressMs: Long,
    lyricsFontSize: Int,
    lyricsLineSpacing: Float,
    lyricsAlignment: Int,
    isPlaying: Boolean,
    progress: Float,
    durationMs: Long,
    isFavorite: Boolean,
    loopMode: LoopMode,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onCycleLoopMode: () -> Unit,
    onMenu: () -> Unit,
    onQueue: () -> Unit
) {
    val accent = LocalAccentColor.current
    val form = LocalAppearance.current.motion["cover_form"]
    Box(modifier = Modifier.fillMaxSize()) {
        if(form==1 && artwork!=null) EdgeArtwork(artwork, edition, lightActive)
        if(form==1 && spectrum!=null) LiveSpectrum(spectrum,Modifier.align(Alignment.Center)
            .fillMaxWidth().fillMaxHeight(.46f), artwork=palette)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            // 顶部留白给左上角模式按钮，避免歌名与其重叠
            Spacer(Modifier.height(if (Styled) 64.dp else 40.dp))
            val heading: @Composable () -> Unit = {
                Text(
                    text = title,
                    color = TextPrimary,
                    style = if (Illustrated) MaterialTheme.typography.headlineMedium else androidx.compose.material3.LocalTextStyle.current,
                    fontSize = if (Styled) 22.sp else 18.sp,
                    fontWeight = themeWeight(FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = if(Ios) TextAlign.Start else TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                artist?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = if(Ios) TextAlign.Start else TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    )
                }

                // 中上：封面（下方叠一层取色晕影，渐变到页面底色，弱化封面边缘切线）
            }
            if (!Styled && form!=1) heading()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (Styled) 0.54f else 0.46f)
                    .then(if (openLyrics == null) Modifier else Modifier.clickable(
                        onClickLabel = stringResource(R.string.play_lyrics_title), onClick = openLyrics)),
                contentAlignment = Alignment.Center
            ) {
                when(form) {
                    1 -> if(artwork==null) SquareArt(null,coverTitle)
                    2 -> CoverDisc(artwork,coverTitle,isPlaying,spectrum,progress,durationMs,onSeek,palette,edition,lightActive)
                    else -> SquareArt(artwork, coverTitle, edition, lightActive)
                }
            }
            if (!Styled && form==1) heading()
            if (Styled) Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(if(Ios) 9.dp else 48.dp))
                Column(Modifier.weight(1f)) { heading() }
                IconButton(onClick = onToggleFavorite) {
                    Icon(if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        stringResource(if (isFavorite) R.string.library_remove_favorite else R.string.library_add_favorite),
                        tint = if (Ios && isFavorite) Color(0xFFFF6386) else if (isFavorite) accent else TextSecondary)
                }
            }

            // 中下上：滚动歌词（默认不可拖动，占比减小让位控制栏）
            ScrollingLyrics(
                lines = lines,
                captionLines = captionLines,
                progressMs = progressMs,
                fontSize = lyricsFontSize,
                lineSpacing = lyricsLineSpacing,
                alignment = lyricsAlignment,
                draggable = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (Styled) 0.18f else 0.26f)
            )

            // 中下下：控制组件
            NormalControls(
                isPlaying = isPlaying,
                progress = progress,
                durationMs = durationMs,
                isFavorite = isFavorite,
                loopMode = loopMode,
                onPlayPause = onPlayPause,
                onPrevious = onPrevious,
                onNext = onNext,
                onSeek = onSeek,
                onToggleFavorite = onToggleFavorite,
                onCycleLoopMode = onCycleLoopMode,
                onMenu = onMenu,
                onQueue = onQueue,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )
        }
    }
}

/** 第 0 页：音效器面板（均衡器：耳机适配 + 混响统一入口）+ 切回沉浸 + 歌曲信息 + 歌曲笔记（折叠）。 */
@Composable
private fun EqualizerPanel(
    audio: com.asmrhelper.domain.model.Audio?,
    eqCurrentPreset: String,
    currentV3Reverb: V3ReverbPreset,
    viewModel: PlayViewModel,
    sceneRoom: V3ReverbPreset,
    playStat: PlayStatEntity?,
    savedNote: String,
    onApplyHeadphonePreset: (HeadphonePreset) -> Unit,
    onResetEq: () -> Unit,
    onApplyV3Reverb: (V3ReverbPreset) -> Unit,
    onOpenSongNote: () -> Unit,
    onToggleMusicStyle: () -> Unit,
    onSearch: (String) -> Unit,
    onBack: () -> Unit
) {
    val accent = LocalAccentColor.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 48.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 切回沉浸模式（主入口）
        item {
            Button(
                onClick = onToggleMusicStyle,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)
            ) {
                Text(stringResource(R.string.play_switch_immersive), fontWeight = themeWeight(FontWeight.SemiBold))
            }
        }

        // ── 均衡器（耳机适配 + 混响统一入口）──
        item { SectionTitle(stringResource(R.string.category_equalizer)) }
        item { HeadphonePicker(eqCurrentPreset, onApplyHeadphonePreset) }
        item {
            Text(
                text = stringResource(R.string.settings_eq_reset),
                color = TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onResetEq() }
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            )
        }
        // 混响（V3，独立于沉浸模式场景效果）
        item { SubTitle(stringResource(R.string.eq_reverb)) }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                V3ReverbPreset.entries.forEach { preset ->
                    Chip(
                        text = if (preset == V3ReverbPreset.NONE && sceneRoom != V3ReverbPreset.NONE)
                            stringResource(R.string.eq_scene_room, stringResource(sceneRoom.labelRes))
                        else stringResource(preset.labelRes),
                        selected = preset == currentV3Reverb
                    ) { onApplyV3Reverb(preset) }
                }
            }
        }

        // ── 歌曲信息（歌手/专辑带小图占位）──
        item { SectionTitle(stringResource(R.string.song_info_title)) }
        item {
            val sourceText = when {
                audio == null -> stringResource(R.string.song_info_source_local)
                audio.sourceId == "netease" -> stringResource(R.string.source_netease)
                audio.sourceId == "qq" -> stringResource(R.string.source_qq)
                audio.sourceId == "kugou" -> stringResource(R.string.source_kugou)
                audio.sourceId.isNotBlank() -> audio.sourceId
                else -> stringResource(R.string.song_info_source_local)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // 歌手无头像数据（首字占位）；专辑用封面图。点击歌手/专辑跳到发现页搜索。
                SongInfoAvatarRow(
                    label = stringResource(R.string.song_info_artist),
                    value = audio?.artist,
                    imageUrl = null,
                    onClick = audio?.artist?.takeIf { it.isNotBlank() }?.let { artist -> { onSearch(artist) } }
                )
                SongInfoAvatarRow(
                    label = stringResource(R.string.song_info_album),
                    value = audio?.album,
                    imageUrl = audio?.coverUrl,
                    onClick = audio?.album?.takeIf { it.isNotBlank() }?.let { album -> { onSearch(album) } }
                )
                InfoRow(stringResource(R.string.song_info_source), sourceText)
                if (audio != null) VideoLinkRow(audio, viewModel)
                InfoRow(
                    stringResource(R.string.song_info_listen_count),
                    playStat?.takeIf { it.listenCount > 0 }?.listenCount?.toString()
                )
                InfoRow(
                    stringResource(R.string.song_info_first_listen),
                    playStat?.takeIf { it.firstListenAt > 0 }?.let { formatDateTime(it.firstListenAt) }
                )
            }
        }

        // ── 歌曲笔记（折叠，点击打开弹窗编辑）──
        item { SectionTitle(stringResource(R.string.song_note_title)) }
        item {
            val preview = savedNote.takeIf { it.isNotBlank() }?.let { n -> if (n.length > 24) n.take(24) + "…" else n }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.md))
                    .background(DarkSurfaceVariant)
                    .clickable { onOpenSongNote() }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = preview ?: stringResource(R.string.song_note_open_hint),
                    color = if (preview != null) TextPrimary else TextHint,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text("›", color = TextSecondary, fontSize = 18.sp, fontWeight = themeWeight(FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    val accent = LocalAccentColor.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent)
        )
        Spacer(Modifier.width(8.dp))
        Text(text, color = TextPrimary, fontSize = 16.sp, fontWeight = themeWeight(FontWeight.SemiBold))
    }
}

@Composable
private fun InfoRow(label: String, value: String?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextSecondary, fontSize = 13.sp)
        Text(value?.takeIf { it.isNotBlank() } ?: "—", color = TextPrimary, fontSize = 13.sp, textAlign = TextAlign.End)
    }
}

/** 分区小标题（低于 SectionTitle 一级的次级标签，如均衡器下的「耳机适配」「混响」）。 */
@Composable
private fun SubTitle(text: String) {
    Text(text, color = TextSecondary, fontSize = 12.sp, fontWeight = themeWeight(FontWeight.Medium))
}

/** 歌曲信息行（歌手/专辑）：左侧小图（有图显示封面、无图用首字头像），右侧值，可点跳搜索。 */
@Composable
private fun SongInfoAvatarRow(label: String, value: String?, imageUrl: String? = null, onClick: (() -> Unit)? = null) {
    val accent = LocalAccentColor.current
    val rowModifier = if (onClick != null) {
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp)
    } else {
        Modifier.fillMaxWidth().padding(vertical = 6.dp)
    }
    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = value?.trim()?.firstOrNull()?.toString() ?: "?",
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = themeWeight(FontWeight.SemiBold)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(label, color = TextSecondary, fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        Text(
            text = value?.takeIf { it.isNotBlank() } ?: "—",
            color = TextPrimary,
            fontSize = 13.sp,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (onClick != null) {
            Spacer(Modifier.width(4.dp))
            Text("›", color = TextSecondary, fontSize = 16.sp, fontWeight = themeWeight(FontWeight.Bold))
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val accent = LocalAccentColor.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(Radius.md))
            .background(if (selected) accent else DarkSurfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(text, color = if (selected) ControlWhite else TextSecondary, fontSize = 13.sp)
    }
}

/** 专辑封面：圆角方片；无封面时显示音符占位。 */
@Composable
private fun ScrollingLyrics(
    lines: List<WordLyricLine>,
    modifier: Modifier = Modifier,
    captionLines: List<WordLyricLine> = emptyList(),
    progressMs: Long,
    fontSize: Int = 16,
    lineSpacing: Float = 1.5f,
    alignment: Int = 0,
    draggable: Boolean = false,
    onExit: (() -> Unit)? = null,
    onLineClick: ((Long) -> Unit)? = null
) {
    val vm = com.asmrhelper.ui.studio.LocalStudio.current.vm
    val selected by vm.lyricsScrollStyle.collectAsStateWithLifecycle()
    if(lines.isEmpty()) {
        Box(modifier.then(if(onExit==null)Modifier else Modifier.clickable(onClick=onExit)),
            contentAlignment=Alignment.Center) { Text(stringResource(R.string.no_lyrics),color=TextSecondary) }
    } else LyricWheel(lines,progressMs,modifier,fontSize,lineSpacing,alignment,selected,captions=captionLines,
        onSeek=if(draggable)onLineClick else null,onExit=onExit)
}

/** 正常模式底部控制组件：细进度条 + 时间，收藏 / 上一曲 / 播放暂停 / 下一曲 / 队列 / 菜单 / 循环。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NormalControls(
    isPlaying: Boolean,
    progress: Float,
    durationMs: Long,
    isFavorite: Boolean,
    loopMode: LoopMode,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onCycleLoopMode: () -> Unit,
    onMenu: () -> Unit,
    onQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    // 四种播放模式各用不同图标区分：播完即停=Stop、单曲=RepeatOne、列表=Repeat、随机=Shuffle。
    // 颜色统一跟随旁边控制按钮（TextPrimary），不再用「灰/亮」表达状态。
    val loopIcon = when (loopMode) {
        LoopMode.NONE -> Icons.Filled.Stop
        LoopMode.SINGLE -> Icons.Filled.RepeatOne
        LoopMode.LIST -> Icons.Filled.Repeat
        LoopMode.SHUFFLE -> Icons.Filled.Shuffle
    }
    var dragValue by remember { mutableStateOf<Float?>(null) }
    val shownValue = dragValue ?: progress.coerceIn(0f, 1f)
    val currentMs = com.asmrhelper.ui.play.seekTimestamp(shownValue, durationMs)

    Column(modifier = modifier) {
        // 细进度条：2dp 轨道 + 白色光晕圆点（复用沉浸模式 FoliaCommandBar 质感）
        Slider(
            value = shownValue,
            scrubbing = dragValue != null,
            onValueChange = { dragValue = it },
            onValueChangeFinished = {
                dragValue?.let { onSeek(com.asmrhelper.ui.play.seekTimestamp(it, durationMs)) }
                dragValue = null
            },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = DarkSurfaceVariant.copy(alpha = 0.6f)
            ),
            thumb = {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.30f), Color.Transparent)
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .background(Color.White, CircleShape)
                    )
                }
            },
            track = { sliderState ->
                SliderDefaults.Track(
                    sliderState = sliderState,
                    modifier = Modifier.height(2.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = DarkSurfaceVariant.copy(alpha = 0.6f)
                    )
                )
            }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatTime(currentMs), color = TextHint, fontSize = 11.sp)
            Text(formatTime(durationMs), color = TextHint, fontSize = 11.sp)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .then(if(Ios) Modifier.panel(48.dp,control=true).padding(vertical=10.dp) else Modifier),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (Styled) {
                IconButton(onClick = onCycleLoopMode) { Icon(loopIcon, stringResource(R.string.ui_loop), tint = TextSecondary) }
                PearlIcon(Icons.Filled.SkipPrevious, stringResource(R.string.play_prev_track), onPrevious)
                PearlIcon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    stringResource(if (isPlaying) R.string.play_pause else R.string.play_play), onPlayPause, primary = true)
                PearlIcon(Icons.Filled.SkipNext, stringResource(R.string.play_next_track), onNext)
                IconButton(onClick = onQueue) { Icon(Icons.AutoMirrored.Filled.QueueMusic, stringResource(R.string.menu_queue), tint = TextSecondary) }
                return@Row
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = stringResource(if (isFavorite) R.string.library_remove_favorite else R.string.library_add_favorite),
                    tint = if (isFavorite) accent else TextSecondary
                )
            }
            IconButton(onClick = onPrevious) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.play_prev_track), tint = TextPrimary)
            }
            IconButton(onClick = onPlayPause) {
                TransportGlyph(isPlaying, stringResource(if (isPlaying) R.string.play_pause else R.string.play_play), TextPrimary, Modifier.size(44.dp))
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.play_next_track), tint = TextPrimary)
            }
            IconButton(onClick = onQueue) {
                Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = stringResource(R.string.menu_queue), tint = TextSecondary)
            }
            IconButton(onClick = onMenu) {
                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.menu_title), tint = TextSecondary)
            }
            IconButton(onClick = onCycleLoopMode) {
                Icon(loopIcon, contentDescription = null, tint = TextPrimary)
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
}

private fun formatDate(ms: Long): String =
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date(ms))

private fun formatDateTime(ms: Long): String =
    java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(ms))

/** 菜单行：左标签 + 可选右值，整行可点。 */
@Composable
private fun MenuRow(label: String, value: String, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
        }
        Text(label, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        if (value.isNotEmpty()) Text(value, color = LocalAccentColor.current, fontSize = 13.sp)
    }
}

/** 歌曲信息行：左标签固定宽度 + 右值。 */
@Composable
private fun SongInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Text(label, color = TextHint, fontSize = 13.sp, modifier = Modifier.width(72.dp))
        Text(value, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
    }
}

/** 歌曲信息行（可点击，如歌手/专辑跳搜索）。 */
@Composable
private fun ClickableSongInfoRow(label: String, value: String, onClick: (() -> Unit)?) {
    val rowModifier = if (onClick != null) {
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp)
    } else {
        Modifier.fillMaxWidth().padding(vertical = 6.dp)
    }
    Row(modifier = rowModifier, verticalAlignment = Alignment.Top) {
        Text(label, color = TextHint, fontSize = 13.sp, modifier = Modifier.width(72.dp))
        Text(value, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        if (onClick != null) {
            Text("›", color = TextSecondary, fontSize = 16.sp, fontWeight = themeWeight(FontWeight.Bold), modifier = Modifier.padding(start = 4.dp))
        }
    }
}

/** 歌曲信息封面行：左侧封面图 + 右侧标题。 */
@Composable
private fun SongInfoCoverRow(coverUrl: String?, title: String?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (coverUrl != null) {
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = title?.takeIf { it.isNotBlank() } ?: stringResource(R.string.common_unknown),
            color = TextPrimary,
            fontSize = 15.sp,
            fontWeight = themeWeight(FontWeight.SemiBold),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun VideoLinkRow(audio: com.asmrhelper.domain.model.Audio, viewModel: PlayViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val key = listOf(audio.sourceId, audio.sourceSongId, audio.title, audio.artist)
    androidx.compose.runtime.key(key) {
        var busy by remember { mutableStateOf(false) }
        var result by remember { mutableStateOf<String?>(null) }
        var searched by remember { mutableStateOf(false) }
        val localScope = rememberCoroutineScope()
        fun open(url: String) {
            try {
                context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
            } catch (_: android.content.ActivityNotFoundException) {
                android.widget.Toast.makeText(context, R.string.mv_no_handler, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        val label = when {
            busy -> R.string.mv_loading
            result != null -> R.string.mv_direct
            searched -> R.string.mv_search
            else -> R.string.mv_find
        }
        ClickableSongInfoRow("MV", stringResource(label), if (busy) null else ({
            if (searched) {
                open(result ?: viewModel.videoSearch(audio))
            } else localScope.launch {
                busy = true
                try {
                    result = viewModel.videoLink(audio)
                    searched = true
                    result?.let { open(it) }
                } finally {
                    busy = false
                }
            }
        }))
    }
}

@Composable
internal fun HeadphonePicker(eqCurrentPreset: String, onApplyHeadphonePreset: (HeadphonePreset) -> Unit) {
    val assets = LocalContext.current.assets
    var profiles by remember(assets) { mutableStateOf(emptyList<HeadphonePreset>()) }
    LaunchedEffect(assets) {
        profiles = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { HeadphonePresets.load(assets) }
    }
    var query by remember { mutableStateOf("") }
    val brands = remember(profiles) { profiles.map { it.brand }.distinct() }
    var selectedBrand by remember(profiles) {
        mutableStateOf(profiles.find { it.model == eqCurrentPreset }?.brand ?: brands.firstOrNull().orEmpty())
    }
    val results = remember(query, profiles, selectedBrand) {
        val term = query.trim().filter { it.isLetterOrDigit() }
        profiles.filter {
            if (term.isEmpty()) it.brand == selectedBrand
            else (it.brand + it.model).filter { c -> c.isLetterOrDigit() }.contains(term, ignoreCase = true)
        }
    }
    val accent = LocalAccentColor.current

    LazyColumn(
        modifier = Modifier.fillMaxWidth().height(310.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 耳机适配
        item {
            SubTitle(stringResource(R.string.eq_headphone_presets))
            Text(stringResource(R.string.eq_curve_note), color = TextSecondary, fontSize = 12.sp)
            OutlinedTextField(value = query, onValueChange = { query = it }, singleLine = true,
                modifier = Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.eq_search_model) + " · " + results.size) })
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                brands.forEach { brand ->
                    Chip(text = brand, selected = query.isBlank() && brand == selectedBrand) { query = ""; selectedBrand = brand }
                }
            }
        }
        items(results, key = { it.model }) { preset ->
            val selected = eqCurrentPreset == preset.model
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) accent.copy(alpha = 0.16f) else DarkSurfaceVariant)
                    .clickable { onApplyHeadphonePreset(preset) }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(preset.model, color = if (selected) accent else TextPrimary, fontSize = 14.sp)
                    Text(if (preset.source.isBlank()) stringResource(R.string.eq_legacy_curve)
                        else "AutoEq · ${preset.source} · %.1f dB".format(preset.preampDb) +
                            if (preset.scaled) stringResource(R.string.eq_scaled_curve) else "",
                        color = TextSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}

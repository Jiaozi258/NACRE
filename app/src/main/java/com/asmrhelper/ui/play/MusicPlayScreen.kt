package com.asmrhelper.ui.play

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import com.asmrhelper.ui.studio.*
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.*
import com.asmrhelper.ui.theme.*
import com.asmrhelper.ui.components.AppField as OutlinedTextField
import com.asmrhelper.ui.components.AppSwitch as Switch
import com.asmrhelper.ui.components.AppSlider as Slider
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.asmrhelper.R
import com.asmrhelper.data.music.isRemoteSong
import com.asmrhelper.domain.model.PlaybackMode
import com.asmrhelper.domain.model.PlaybackBackgroundMode
import com.asmrhelper.domain.model.PlaybackQuality
import com.asmrhelper.ui.components.FrostedAlertDialog
import com.asmrhelper.ui.components.HeartbeatEcgOverlay
import com.asmrhelper.ui.components.ModeToggleButton
import com.asmrhelper.ui.play.folia.AudioReactiveBackground
import com.asmrhelper.ui.play.folia.FoliaCommandBar
import com.asmrhelper.ui.playlist.PlaylistViewModel
import com.asmrhelper.ui.theme.DarkSurfaceVariant
import com.asmrhelper.ui.theme.FrostedSurface
import com.asmrhelper.ui.theme.ErrorRed
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.TextHint
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary
import com.asmrhelper.ui.theme.appleClickable
import com.asmrhelper.util.LyricMode
import com.asmrhelper.util.LyricCaptionMode
import com.asmrhelper.util.ShareHelper
import kotlinx.coroutines.delay

/**
 * MUSIC 模式 Folia 风格播放页。
 *
 * 布局：全屏双色调封面背景 → 顶部灵动岛 + 左上角淡出式模式按钮 + 右上角导航菜单
 * → 音频可视化 → 歌名/艺术家 → 居中歌词 → 底部悬浮控制条。
 * 音效器/切片/工具箱/歌单/定时/歌词编辑对话框自 `PlayScreenV2` 原样迁入。
 */
@Composable
fun MusicPlayScreen(
    pageVisible: Boolean = true,
    onNavigateToPlaylist: () -> Unit = {},
    onNavigateToLibrary: (Int) -> Unit = {},
    onNavigateToBackground: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToSlideshow: () -> Unit = {},
    onNavigateToTriggerPad: () -> Unit = {},
    onNavigateToSleepJournal: () -> Unit = {},
    onToggleMode: () -> Unit = {},
    onToggleMusicStyle: () -> Unit = {},
    controlsEntered: Boolean = false,
    onControlsEntered: () -> Unit = {}
) {
    val viewModel: PlayViewModel = hiltViewModel()
    val playlistViewModel: PlaylistViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lyrics by viewModel.lyrics.collectAsStateWithLifecycle()
    val rawLyricsText by viewModel.rawLyricsText.collectAsStateWithLifecycle()
    val studio = LocalStudio.current
    val look = LocalAppearance.current
    val backgroundMode by viewModel.backgroundMode.collectAsStateWithLifecycle()
    val backgroundContrastMode by viewModel.backgroundContrastMode.collectAsStateWithLifecycle()
    val blurBackgroundImage by viewModel.blurBackgroundImage.collectAsStateWithLifecycle()
    val playbackQuality by viewModel.playbackQuality.collectAsStateWithLifecycle()
    val lyricOffsetMs by viewModel.lyricOffsetMs.collectAsStateWithLifecycle()
    val currentFavorite by viewModel.currentFavorite.collectAsStateWithLifecycle()
    val favoritePulse by viewModel.favoritePulse.collectAsStateWithLifecycle()
    val effectsEnabled by viewModel.ambianceEffectsEnabled.collectAsStateWithLifecycle()
    val visualizerEnabled by viewModel.visualizerEnabled.collectAsStateWithLifecycle()
    val storedLyricsMode by viewModel.lyricsMode.collectAsStateWithLifecycle()
    val lyricsFontSize by viewModel.lyricsFontSizeImmersive.collectAsStateWithLifecycle()
    val lyricsShadowEnabled by viewModel.lyricsShadowEnabled.collectAsStateWithLifecycle()
    val lyricsLineSpacing by viewModel.lyricsLineSpacingImmersive.collectAsStateWithLifecycle()
    val lyricsAlignment by viewModel.lyricsAlignment.collectAsStateWithLifecycle()
    val lyricsScrollStyle by viewModel.lyricsScrollStyle.collectAsStateWithLifecycle()
    val lyricCaptionMode by viewModel.lyricCaptionMode.collectAsStateWithLifecycle()
    val translatedLyrics by viewModel.translatedLyrics.collectAsStateWithLifecycle()
    val romanizedLyrics by viewModel.romanizedLyrics.collectAsStateWithLifecycle()

    var showTimerDialog by remember { mutableStateOf(false) }
    var showLyricsDialog by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showEffectsDialog by remember { mutableStateOf(false) }
    var showSliceDialog by remember { mutableStateOf(false) }
    var showToolboxDialog by remember { mutableStateOf(false) }
    var showBinauralDialog by remember { mutableStateOf(false) }
    var showNoiseDialog by remember { mutableStateOf(false) }
    var showAmbientDialog by remember { mutableStateOf(false) }
    val listenTogetherViewModel: ListenTogetherViewModel = hiltViewModel()
    val listenTogetherState by listenTogetherViewModel.state.collectAsStateWithLifecycle()
    var showListenTogetherDialog by remember { mutableStateOf(false) }
    var showMoreDialog by remember { mutableStateOf(false) }
    var showSongInfoDialog by remember { mutableStateOf(false) }
    var showBackgroundDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showLyricOffsetDialog by remember { mutableStateOf(false) }
    var showLyricCaptionDialog by remember { mutableStateOf(false) }
    var showBluetoothDialog by remember { mutableStateOf(false) }

    // 模式按钮 2 秒无交互淡出；任意触摸递增 tick 重置计时（Review Focus #6）。
    var interactionTick by remember { mutableIntStateOf(0) }
    var controlsVisible by remember { mutableStateOf(true) }
    LaunchedEffect(interactionTick) {
        controlsVisible = true
        delay(2000)
        controlsVisible = false
    }
    val modeButtonAlpha by animateFloatAsState(
        targetValue = if (controlsVisible) 1f else 0f,
        animationSpec = tween(Style.motion(LowMotion, 300)),
        label = "modeButtonAlpha"
    )

    val currentAudio = state.playerState.currentAudio
    val context = LocalContext.current
    val performance = rememberStageSettings()
    val lyricsMode = if (performance.jumpFallback) LyricMode.JUMP else storedLyricsMode
    var reveal by remember { mutableIntStateOf(0) }
    val dockHeight = remember { mutableIntStateOf(0) }
    val speed by viewModel.playbackSpeed.collectAsStateWithLifecycle()
    val coverUrl = currentAudio?.coverUrl
    // 本地文件无 coverUrl 时用内嵌图做背景模糊，避免与真实封面"匹配不上"
    val coverFilePath = currentAudio?.takeIf { !it.isRemoteSong() }?.filePath
    val artwork = coverUrl?.takeIf { it.isNotBlank() } ?: com.asmrhelper.ui.play.folia.rememberEmbeddedArt(coverFilePath)
    val palette = com.asmrhelper.ui.play.folia.rememberPlaybackColors(artwork, backgroundContrastMode)
    val progressMs = state.playerState.progressMs
    val durationMs = state.playerState.durationMs

    val flowing = Ios && look.musicBase && look.glass.background > 0
    val custom = flowing || !Styled || !look.musicBase
    val darkBackdrop = flowing || custom && musicBackdropDark(backgroundMode, state.backgroundImagePath)
    val playerColors = if (custom) LocalAppColors.current.forBackdrop(darkBackdrop) else LocalAppColors.current
    PlayerBars(pageVisible,playerColors.textPrimary)
    val playerAccent = if (flowing) Color.White else if (custom) Style.selectedPlaybackAccent(darkBackdrop) else LocalAccentColor.current
    PlayerLens(
        modifier = Modifier
            .fillMaxSize()
            .pureGesture { interactionTick++; reveal++ }
    ) {
        AudioReactiveBackground(coverUrl, viewModel, Modifier.fillMaxSize().lensSource(), backgroundMode, contrastMode = backgroundContrastMode, existingArt = artwork, customImagePath = state.backgroundImagePath, blurCustomImage = blurBackgroundImage, visualizerEnabled = visualizerEnabled && look.motion["music_layer"] != 3, lyricLayer = true, palette = palette,
            motionActive = pageVisible && state.playerState.isPlaying)

        // 收藏歌曲时闪过的心率图心跳指示符（播放界面特效）
        HeartbeatEcgOverlay(
            trigger = favoritePulse,
            enabled = effectsEnabled,
            color = LocalAccentColor.current,
            modifier = Modifier.fillMaxSize()
        )

        BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = 20.dp)) {
            val available = maxHeight
            val captions = remember(lyrics, lyricCaptionMode, translatedLyrics, romanizedLyrics) {
                com.asmrhelper.util.alignCaptions(lyrics, lyricCaptionMode, translatedLyrics, romanizedLyrics)
            }
            CompositionLocalProvider(LocalAppColors provides playerColors, LocalAccentColor provides playerAccent) {
                // Keep line breaks and animation state stable while the island moves.
                val stage = Modifier.fillMaxSize().padding(top = 34.dp, bottom = 82.dp).graphicsLayer {
                    val overlap = (dockHeight.intValue - 82.dp.toPx()).coerceAtLeast(0f)
                    val fraction = (overlap / size.height.coerceAtLeast(1f)).coerceIn(0f, .76f)
                    // Leave the reading position alone until controls approach the main line.
                    val compact = performance.style == Performance.CLOCK || performance.style == Performance.POSTER
                    val shift = if (compact) fraction else (fraction-.17f).coerceAtLeast(0f)
                    translationY = -size.height * shift * .5f
                    scaleX = 1f - shift * if (compact) .96f else .60f
                    scaleY = scaleX
                    clip = true
                }
                if (lyrics.isNotEmpty()) androidx.compose.runtime.key(currentAudio?.sourceId,
                    currentAudio?.sourceSongId, currentAudio?.filePath, currentAudio?.id) {
                    PerformanceStage(performance, viewModel, lyrics, progressMs, lyricOffsetMs.toLong(),
                        pageVisible && state.playerState.isPlaying, speed, lyricsFontSize, lyricsLineSpacing,
                        lyricsShadowEnabled, lyricsAlignment, captions, artwork, stage, lyricsMode, lyricsScrollStyle,
                        state.displayTitle, currentAudio?.artist.orEmpty(), durationMs, palette.first,
                        onBlank = { interactionTick++; reveal++ }) {
                        viewModel.seekTo(lyricSeekMs(it, lyricOffsetMs.toLong()))
                    }
                }
            }
            if (performance.open) Box(Modifier.matchParentSize().pointerInput(Unit) {
                detectTapGestures { performance.open = false }
            })
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().onSizeChanged {
                dockHeight.intValue = it.height
            }, horizontalAlignment = Alignment.CenterHorizontally) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = performance.open, modifier = Modifier.weight(1f, fill = false),
                    enter = androidx.compose.animation.fadeIn(tween(Style.motion(LowMotion, 160))) +
                        androidx.compose.animation.expandVertically(tween(Style.motion(LowMotion, 200)), Alignment.Bottom),
                    exit = androidx.compose.animation.fadeOut(tween(Style.motion(LowMotion, 130))) +
                        androidx.compose.animation.shrinkVertically(tween(Style.motion(LowMotion, 175)), Alignment.Bottom)
                ) {
                    StageControls(performance, background = { showBackgroundDialog = true },
                        subtitles = { showLyricCaptionDialog = true })
                }
                FoliaCommandBar(
                    title = state.displayTitle.ifEmpty { stringResource(R.string.play_not_playing) },
                    artist = state.playerState.currentAudio?.artist,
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
                    onBluetoothDevices = { showBluetoothDialog = true },
                    onMore = { showMoreDialog = true },
                    holdOpen = performance.open || showMoreDialog || showBackgroundDialog || showLyricCaptionDialog,
                    reveal = reveal,
                    onAddToPlaylist = { showPlaylistDialog = true },
                    onToggleMusicStyle = onToggleMusicStyle,
                    timerActive = state.timerActive,
                    timerRemainingMs = state.timerRemainingMs,
                    artwork = artwork,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = available * if (performance.open) .39f else .67f)
                        .padding(bottom = 12.dp)
                )
            }
        }



        // 左上角模式切换按钮（2 秒淡出，触摸恢复）
        CompositionLocalProvider(LocalAppColors provides (if (Ios) playerColors else LocalAppColors.current)) {
        ModeToggleButton(
            mode = PlaybackMode.MUSIC,
            onToggle = { if (controlsVisible) onToggleMode() else interactionTick++ },
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(top = 6.dp, start = 16.dp)
                .alpha(modeButtonAlpha)
        )

        }
    }

    // ── 更多菜单 ───────────────────────────────────────
    if (showListenTogetherDialog) {
        ListenTogetherDialog(listenTogetherViewModel) { showListenTogetherDialog = false }
    }
    if (showMoreDialog) {
        FrostedAlertDialog(
            playerMenu = true,
            sheet = true,
            onDismissRequest = { showMoreDialog = false },
            title = { Text(state.displayTitle.ifEmpty { stringResource(R.string.play_not_playing) }, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(
                    modifier = if (Ios) Modifier else Modifier.height(520.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (Styled || studio.musicOrder.isNotEmpty()) {
                        MusicShortcuts(
                            timer = { showMoreDialog = false; showTimerDialog = true },
                            quality = { showMoreDialog = false; showQualityDialog = true },
                            effects = { showMoreDialog = false; showEffectsDialog = true },
                            toolbox = { showMoreDialog = false; showToolboxDialog = true },
                            info = { showMoreDialog = false; showSongInfoDialog = true },
                            share = { showMoreDialog = false; currentAudio?.let { ShareHelper.share(context, it) } }
                        )
                    }
                    MoreRow(stringResource(R.string.listen_together_title),
                        if (listenTogetherState.inRoom) stringResource(R.string.room_active) else "", Icons.Filled.Group) {
                        showMoreDialog = false
                        showListenTogetherDialog = true
                    }
                    Entry(Panel.CLIP) { showMoreDialog = false }
                    Entry(Panel.PURE) { showMoreDialog = false }
                    Entry(Panel.BACKDROP) { showMoreDialog = false }
                    Entry(Panel.LAYOUT) { studio.layoutMusic = true; showMoreDialog = false }
                    if ((!Styled && studio.musicOrder.isEmpty()) || !musicVisible(studio,0)) MoreRow(stringResource(R.string.menu_timer), "", Icons.Filled.Timer) { showMoreDialog = false; showTimerDialog = true }
                    if (!musicVisible(studio,5)) MoreRow(stringResource(R.string.menu_song_info), "", Icons.Filled.Info) { showMoreDialog = false; showSongInfoDialog = true }
                    if ((!Styled && studio.musicOrder.isEmpty()) || !musicVisible(studio,3)) MoreRow(stringResource(R.string.menu_share), "", Icons.Filled.Share) {
                        showMoreDialog = false
                        currentAudio?.let { ShareHelper.share(context, it) }
                    }
                    MoreRow(stringResource(R.string.lyric_stage), performance.style.label(
                        androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language != "zh"),
                        Icons.Filled.GraphicEq) { showMoreDialog = false; performance.open = true }
                    MoreRow(stringResource(R.string.menu_lyric_offset), "", Icons.Filled.Schedule) { showMoreDialog = false; showLyricOffsetDialog = true }
                    MoreRow(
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
                    ) {
                        showMoreDialog = false; showLyricCaptionDialog = true
                    }
                    MoreRow(
                        stringResource(R.string.lyric_mode),
                        stringResource(if (lyricsMode == LyricMode.SCROLL) R.string.lyric_mode_scroll else R.string.lyric_mode_jump),
                        Icons.AutoMirrored.Filled.Notes
                    ) {
                        performance.style = Performance.ORIGINAL
                        performance.jumpFallback = false
                        performance.save()
                        viewModel.setLyricsMode(if (lyricsMode == LyricMode.SCROLL) LyricMode.JUMP else LyricMode.SCROLL)
                    }
                    MoreRow(stringResource(R.string.menu_queue), "", Icons.AutoMirrored.Filled.QueueMusic) { showMoreDialog = false; showQueueDialog = true }
                    MoreRow(stringResource(R.string.menu_background), "", Icons.Filled.Image) { showMoreDialog = false; showBackgroundDialog = true }
                    if ((!Styled && studio.musicOrder.isEmpty()) || !musicVisible(studio,1)) MoreRow(stringResource(R.string.menu_quality), "", Icons.Filled.HighQuality) { showMoreDialog = false; showQualityDialog = true }
                    MoreRow(stringResource(R.string.menu_lyrics_edit), "", Icons.Filled.Edit) { showMoreDialog = false; showLyricsDialog = true }
                    // 本地播放列表按 Audio.id 索引，在线歌曲（QQ 非数字 mid / 网易云远程 id）
                    // 无法加入本地歌单——隐藏入口，避免写入悬空的 audioId。
                    if (state.playerState.currentAudio?.isRemoteSong() != true) {
                        MoreRow(stringResource(R.string.menu_playlist), "", Icons.AutoMirrored.Filled.PlaylistPlay) { showMoreDialog = false; showPlaylistDialog = true }
                    }
                    if (!musicVisible(studio,4)) MoreRow(stringResource(R.string.menu_toolbox), "", Icons.Filled.Build) { showMoreDialog = false; showToolboxDialog = true }
                    if ((!Styled && studio.musicOrder.isEmpty()) || !musicVisible(studio,2)) MoreRow(stringResource(R.string.menu_effects), "", Icons.Filled.GraphicEq) { showMoreDialog = false; showEffectsDialog = true }
                    MoreRow(stringResource(R.string.menu_slice), "", Icons.Filled.ContentCut) { showMoreDialog = false; showSliceDialog = true }
                    run {
                        MoreRow(stringResource(R.string.library_title), "", Icons.Filled.LibraryMusic) { showMoreDialog = false; onNavigateToLibrary(0) }
                        MoreRow(stringResource(R.string.play_menu_playlist), "", Icons.AutoMirrored.Filled.QueueMusic) { showMoreDialog = false; onNavigateToPlaylist() }
                        MoreRow(stringResource(R.string.play_menu_images), "", Icons.Filled.Slideshow) { showMoreDialog = false; onNavigateToSlideshow() }
                        MoreRow(stringResource(R.string.play_menu_background), "", Icons.Filled.Image) { showMoreDialog = false; onNavigateToBackground() }
                        MoreRow(stringResource(R.string.play_menu_trigger_pad), "", Icons.Filled.GraphicEq) { showMoreDialog = false; onNavigateToTriggerPad() }
                        MoreRow(stringResource(R.string.play_menu_sleep_journal), "", Icons.Filled.Bedtime) { showMoreDialog = false; onNavigateToSleepJournal() }
                        if (!Ios) MoreRow(stringResource(R.string.settings_title), "", Icons.Filled.Settings) { showMoreDialog = false; onNavigateToSettings() }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMoreDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 歌词副文本（翻译/谐音）选择 ──────────────────────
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
                        TextButton(onClick = {
                            viewModel.setLyricCaptionMode(mode)
                            showLyricCaptionDialog = false
                        }) {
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

    // ── 歌曲信息对话框 ─────────────────────────────────
    if (showSongInfoDialog) {
        val audio = state.playerState.currentAudio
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
                    SongInfoRow(stringResource(R.string.song_info_title), audio?.title?.takeIf { it.isNotBlank() } ?: stringResource(R.string.common_unknown))
                    SongInfoRow(stringResource(R.string.song_info_artist), audio?.artist?.takeIf { it.isNotBlank() } ?: stringResource(R.string.common_unknown))
                    SongInfoRow(stringResource(R.string.song_info_album), audio?.album?.takeIf { it.isNotBlank() } ?: stringResource(R.string.common_unknown))
                    SongInfoRow(stringResource(R.string.song_info_source), sourceText)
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

    // ── 背景选择对话框 ─────────────────────────────────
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
                    // 自定义图片：同 ASMR 界面，跳转背景图库上传/选用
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

    // ── 蓝牙设备对话框 ─────────────────────────────────
    if (showBluetoothDialog) {
        val devices = remember { viewModel.connectedAudioDevices() }
        FrostedAlertDialog(
            sheet = true, scroll = true,
            onDismissRequest = { showBluetoothDialog = false },
            title = { Text(stringResource(R.string.bluetooth_device_title), color = TextPrimary) },
            text = {
                if (devices.isEmpty()) {
                    Text(stringResource(R.string.bluetooth_none_connected), color = TextSecondary, fontSize = 14.sp)
                } else {
                    Column {
                        devices.forEach { name ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
                            ) {
                                Icon(Icons.Filled.Bluetooth, contentDescription = null, tint = LocalAccentColor.current, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(name, color = TextPrimary, fontSize = 14.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showBluetoothDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 音质选择对话框 ─────────────────────────────────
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

    // ── 当前播放队列对话框 ─────────────────────────────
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
                                .appleClickable { viewModel.playInQueue(playlist[index], playlist) }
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

    // ── 歌词偏移校准对话框 ─────────────────────────────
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

    // ── 定时对话框 ─────────────────────────────────────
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

    // ── 歌词编辑浮层 ───────────────────────────────────
    if (showLyricsDialog) {
        var lyricText by remember(showLyricsDialog) { mutableStateOf(rawLyricsText) }
        FrostedAlertDialog(
            scroll = true,
            onDismissRequest = { showLyricsDialog = false },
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
                TextButton(
                    onClick = {
                        viewModel.saveLyrics(lyricText)
                        showLyricsDialog = false
                    }
                ) {
                    Text(stringResource(R.string.play_save_lyrics), color = LocalAccentColor.current)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLyricsDialog = false }) {
                    Text(stringResource(R.string.common_close), color = TextSecondary)
                }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 添加到播放列表对话框 ───────────────────────────
    if (showPlaylistDialog) {
        val playlists by playlistViewModel.playlists.collectAsStateWithLifecycle()
        var showCreateDialog by remember { mutableStateOf(false) }
        val currentAudio = state.playerState.currentAudio

        FrostedAlertDialog(
            sheet = true,
            onDismissRequest = { showPlaylistDialog = false },
            title = { Text(stringResource(R.string.play_add_to_playlist), color = TextPrimary) },
            text = {
                Column(
                    modifier = Modifier
                        .height(280.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    TextButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.play_new_playlist), color = LocalAccentColor.current, fontSize = 14.sp)
                    }
                    HorizontalDivider(color = DarkSurfaceVariant.copy(alpha = 0.5f))
                    if (playlists.isEmpty()) {
                        Text(stringResource(R.string.play_no_playlists), color = TextHint, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
                    }
                    playlists.forEach { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    currentAudio?.let { audio ->
                                        if (audio.isRemoteSong()) {
                                            playlistViewModel.addRemoteAudioToPlaylist(pl.id, audio)
                                        } else {
                                            playlistViewModel.addAudioToPlaylist(pl.id, audio.id)
                                        }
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

        if (showCreateDialog) {
            var name by remember { mutableStateOf("") }
            FrostedAlertDialog(
                scroll = true,
                onDismissRequest = { showCreateDialog = false },
                title = { Text(stringResource(R.string.play_create_playlist_title), color = TextPrimary) },
                text = {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text(stringResource(R.string.play_playlist_name), color = TextHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (name.isNotBlank()) {
                                playlistViewModel.createPlaylist(name)
                                showCreateDialog = false
                            }
                        },
                        enabled = name.isNotBlank()
                    ) { Text(stringResource(R.string.play_create), color = LocalAccentColor.current) }
                },
                dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text(stringResource(R.string.common_cancel), color = TextSecondary) } },
                containerColor = FrostedSurface,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }

    // ── 音效器对话框 ───────────────────────────────────
    if (showEffectsDialog) {
        MusicEffectsDialog(viewModel = viewModel, onDismiss = { showEffectsDialog = false })
    }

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

    // ── 工具箱对话框 ───────────────────────────────────
    if (showToolboxDialog) {
        FrostedAlertDialog(
            sheet = true,
            onDismissRequest = { showToolboxDialog = false },
            title = { Text(stringResource(R.string.play_toolbox_title), color = TextPrimary) },
            text = {
                Column(
                    modifier = Modifier
                        .height(360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    val noiseLabel = if (state.noiseActive) {
                        when (state.noiseType) { "PINK" -> stringResource(R.string.play_noise_pink); "BROWN" -> stringResource(R.string.play_noise_brown); else -> stringResource(R.string.play_noise_white) }
                    } else stringResource(R.string.play_noise_generate)
                    val spatialLabel = when (state.spatialMode) {
                        "D3" -> stringResource(R.string.play_spatial_3d); "SWEEP" -> stringResource(R.string.play_spatial_sweep); "CIRCLE" -> stringResource(R.string.play_spatial_circle); "WIDE" -> stringResource(R.string.play_spatial_wide)
                        else -> stringResource(R.string.play_spatial_3d_off)
                    }
                    val binauralLabel = state.binauralPreset?.nameRes
                        ?.let { stringResource(R.string.play_binaural_preset, stringResource(it)) } ?: stringResource(R.string.play_binaural_full)

                    val tools = listOf(
                        Triple(stringResource(R.string.play_ambient), state.playerState.isBackgroundPlaying) { showAmbientDialog = true },
                        Triple(binauralLabel, state.binauralActive) { showBinauralDialog = true },
                        Triple(noiseLabel, state.noiseActive) { showNoiseDialog = true },
                        Triple(spatialLabel, state.spatialMode != "OFF") { viewModel.cycleSpatialMode() },
                        Triple(stringResource(R.string.play_haptic_feedback), state.hapticEnabled) { viewModel.toggleHaptic() },
                        Triple(stringResource(R.string.play_fade_out), false) { showToolboxDialog = false; viewModel.fadeOut(5000L) },
                    )
                    tools.forEach { (label, active, action) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .appleClickable { action() }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                color = if (active) LocalAccentColor.current else TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (active) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = LocalAccentColor.current, modifier = Modifier.size(18.dp))
                            }
                        }
                        HorizontalDivider(color = DarkSurfaceVariant.copy(alpha = 0.3f))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showToolboxDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) }
            },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 双耳节拍选择对话框 ─────────────────────────────
    if (showBinauralDialog) {
        FrostedAlertDialog(
            sheet = true,
            onDismissRequest = { showBinauralDialog = false },
            title = { Text(stringResource(R.string.play_binaural_title), color = TextPrimary) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    com.asmrhelper.player.BinauralPreset.PRESETS.groupBy { it.category }.forEach { (category, presets) ->
                        Text(category, color = TextHint, fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
                        presets.forEach { preset ->
                            val isActive = state.binauralActive && state.binauralPreset == preset
                            TextButton(
                                onClick = { viewModel.toggleBinaural(preset) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isActive) "▶ ${stringResource(preset.nameRes)}" else "${stringResource(preset.nameRes)}  (${stringResource(preset.descriptionRes)})",
                                    color = if (isActive) LocalAccentColor.current else TextSecondary,
                                    fontSize = 14.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    if (state.binauralActive) {
                        HorizontalDivider(color = DarkSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.common_volume), color = TextSecondary, fontSize = 12.sp)
                            Slider(
                                value = state.binauralVolume,
                                onValueChange = { viewModel.setBinauralVolume(it) },
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = LocalAccentColor.current, activeTrackColor = LocalAccentColor.current)
                            )
                            Text("${(state.binauralVolume * 100).toInt()}%", color = TextHint, fontSize = 11.sp)
                        }
                        TextButton(
                            onClick = { viewModel.stopBinaural(); showBinauralDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.play_stop_binaural), color = ErrorRed, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showBinauralDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) } },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 噪音生成选择对话框 ─────────────────────────────
    if (showNoiseDialog) {
        FrostedAlertDialog(
            sheet = true, scroll = true,
            onDismissRequest = { showNoiseDialog = false },
            title = { Text(stringResource(R.string.play_noise_title), color = TextPrimary) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "WHITE" to R.string.play_noise_white_desc,
                        "PINK" to R.string.play_noise_pink_desc,
                        "BROWN" to R.string.play_noise_brown_desc
                    ).forEach { (type, descRes) ->
                        val desc = stringResource(descRes)
                        val isActive = state.noiseActive && state.noiseType == type
                        TextButton(
                            onClick = { viewModel.toggleNoise(com.asmrhelper.player.NoiseType.valueOf(type)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isActive) "▶ $desc" else desc,
                                color = if (isActive) LocalAccentColor.current else TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                    if (state.noiseActive) {
                        HorizontalDivider(color = DarkSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.common_volume), color = TextSecondary, fontSize = 12.sp)
                            Slider(
                                value = state.noiseVolume,
                                onValueChange = { viewModel.setNoiseVolume(it) },
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = LocalAccentColor.current, activeTrackColor = LocalAccentColor.current)
                            )
                            Text("${(state.noiseVolume * 100).toInt()}%", color = TextHint, fontSize = 11.sp)
                        }
                        TextButton(
                            onClick = { viewModel.stopNoise(); showNoiseDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.play_stop_noise), color = ErrorRed, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showNoiseDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) } },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── 环境音选择对话框 ───────────────────────────────
    if (showAmbientDialog) {
        FrostedAlertDialog(
            sheet = true,
            onDismissRequest = { showAmbientDialog = false },
            title = { Text(stringResource(R.string.play_ambient_title), color = TextPrimary) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Entry(Panel.MIX) { showAmbientDialog = false }
                    Text(stringResource(R.string.play_builtin_sounds), color = TextHint, fontSize = 12.sp, fontWeight = themeWeight(FontWeight.Medium), modifier = Modifier.padding(bottom = 4.dp))
                    com.asmrhelper.domain.model.AmbientSource.BUILT_IN.forEach { source ->
                        val isBuiltInSelected = state.selectedAmbientPath == source.sourcePath
                        val isBuiltInPlaying = state.playerState.isBackgroundPlaying && isBuiltInSelected
                        TextButton(
                            onClick = { if (isBuiltInPlaying) viewModel.toggleBackground() else viewModel.playBuiltInAmbient(source); showAmbientDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(source.labelRes), color = if (isBuiltInSelected) LocalAccentColor.current else TextSecondary, fontSize = 14.sp)
                                Text(
                                    text = when { isBuiltInPlaying -> stringResource(R.string.play_playing); isBuiltInSelected -> stringResource(R.string.play_selected); else -> "" },
                                    color = if (isBuiltInPlaying) LocalAccentColor.current else TextHint,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = DarkSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))

                    Text(stringResource(R.string.play_imported_ambient), color = TextHint, fontSize = 12.sp, fontWeight = themeWeight(FontWeight.Medium), modifier = Modifier.padding(bottom = 4.dp))

                    if (state.ambientAudios.isEmpty()) {
                        Text(stringResource(R.string.play_no_ambient), color = TextHint, fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp))
                    }
                    state.ambientAudios.forEach { path ->
                        val name = path.substringAfterLast('/')
                        val isSelected = state.selectedAmbientPath == path
                        val isPlaying = state.playerState.isBackgroundPlaying && isSelected
                        TextButton(
                            onClick = {
                                if (isSelected && isPlaying) {
                                    viewModel.toggleBackground()
                                } else {
                                    viewModel.selectAmbientAudio(path)
                                }
                                showAmbientDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(name, color = if (isSelected) LocalAccentColor.current else TextSecondary, fontSize = 14.sp)
                                Text(
                                    text = when { isPlaying -> stringResource(R.string.play_playing); isSelected -> stringResource(R.string.play_selected); else -> "" },
                                    color = if (isPlaying) LocalAccentColor.current else TextHint,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = DarkSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.play_ambient_loop), color = TextSecondary, fontSize = 14.sp)
                            Text(stringResource(R.string.play_ambient_loop_desc), color = TextHint, fontSize = 11.sp)
                        }
                        Switch(
                            checked = state.playerState.ambientLoopEnabled,
                            onCheckedChange = { viewModel.toggleAmbientLoop() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = LocalAccentColor.current,
                                checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f)
                            )
                        )
                    }

                    if (state.playerState.isBackgroundPlaying) {
                        HorizontalDivider(color = DarkSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
                        TextButton(
                            onClick = { viewModel.toggleBackground(); showAmbientDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.play_stop_ambient), color = ErrorRed, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showAmbientDialog = false }) { Text(stringResource(R.string.common_close), color = TextSecondary) } },
            containerColor = FrostedSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

/** 「更多」菜单里的一行：左侧 label、右侧当前值，点击执行 [onClick]。 */
@Composable
private fun MoreRow(label: String, value: String, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .appleClickable { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
        }
        Text(label, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        if (value.isNotEmpty()) {
            Text(value, color = LocalAccentColor.current, fontSize = 13.sp)
        }
    }
}

/** 「歌曲信息」里的一行：左侧标签、右侧值。 */
@Composable
private fun SongInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(label, color = TextHint, fontSize = 13.sp, modifier = Modifier.width(72.dp))
        Text(value, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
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

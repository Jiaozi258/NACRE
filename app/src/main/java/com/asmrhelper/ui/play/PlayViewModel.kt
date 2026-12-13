package com.asmrhelper.ui.play

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.asmrhelper.R
import com.asmrhelper.domain.model.AmbientSource
import com.asmrhelper.domain.model.Audio
import com.asmrhelper.domain.model.LoopMode
import com.asmrhelper.domain.model.PlaybackBackgroundMode
import com.asmrhelper.domain.model.PlaybackMode
import com.asmrhelper.domain.model.PlaybackQuality
import com.asmrhelper.domain.model.PlayerState
import com.asmrhelper.domain.repository.AudioRepository
import com.asmrhelper.domain.repository.PlayStatRepository
import com.asmrhelper.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.asmrhelper.data.local.db.entity.BookmarkEntity
import com.asmrhelper.data.local.db.entity.PlayStatEntity
import com.asmrhelper.data.local.db.entity.SceneEntity
import com.asmrhelper.data.repository.BookmarkRepository
import com.asmrhelper.data.repository.SceneRepository
import com.asmrhelper.data.SongNoteStore
import com.asmrhelper.data.music.MusicSourceManager
import com.asmrhelper.data.music.RemoteFavoritesStore
import com.asmrhelper.data.music.isRemoteSong
import com.asmrhelper.data.music.toSecondaryWordLines
import com.asmrhelper.data.music.toWordLyricLines
import com.asmrhelper.player.AudioVisualizerController
import com.asmrhelper.player.BinauralBeatEngine
import com.asmrhelper.player.EqualizerController
import com.asmrhelper.player.BinauralPreset
import com.asmrhelper.player.HapticFeedbackController
import com.asmrhelper.player.NoiseGenerator
import com.asmrhelper.player.NoiseType
import com.asmrhelper.player.PlayerEvent
import com.asmrhelper.player.AudioDeviceMonitor
import com.asmrhelper.player.PlayerManager
import com.asmrhelper.player.SpatialAudioController
import com.asmrhelper.player.SpatialMode
import com.asmrhelper.player.SceneEffectsController
import com.asmrhelper.player.SceneEffect
import com.asmrhelper.player.EqPreset
import com.asmrhelper.player.V3ReverbController
import com.asmrhelper.player.V3ReverbPreset
import com.asmrhelper.util.LrcParser
import com.asmrhelper.util.LyricCaptionMode
import com.asmrhelper.util.LyricMode
import com.asmrhelper.util.LyricScrollStyle
import com.asmrhelper.util.WordLyricLine
import com.asmrhelper.util.toWordLyricLines
import com.asmrhelper.util.LyricsStore
import com.asmrhelper.ui.games.MiniGame
import com.asmrhelper.util.maskPrivacy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TriggerEffectConfig(
    val color: Long = 0xFFFFFFFF,
    val emoji: String = "",
    val animationType: Int = 0 // 0=spray, 1=flash, 2=fountain
)

data class PlayUiState(
    val playerState: PlayerState = PlayerState(),
    val audioList: List<Audio> = emptyList(),
    val displayTitle: String = "",
    val backgroundImagePath: String? = null,
    val backgroundColorIndex: Int = 0,
    val menuExpanded: Boolean = false,
    // 睡眠定时器
    val timerMinutes: Int = 0,
    val timerRemainingMs: Long = 0L,
    val timerActive: Boolean = false,
    val stopAfterCurrent: Boolean = false,
    // 番茄钟
    val pomodoroActive: Boolean = false,
    val pomodoroIsFocus: Boolean = true,
    val pomodoroCycle: Int = 0,
    val pomodoroRemainingMs: Long = 0L,
    val pomodoroFocusMinutes: Int = 25,
    val pomodoroBreakMinutes: Int = 5,
    val pomodoroCustomFocusMin: Int = 25,
    val pomodoroCustomBreakMin: Int = 5,
    // 双耳节拍
    val binauralActive: Boolean = false,
    val binauralPreset: BinauralPreset? = null,
    // 催眠模式
    val hypnosisEnabled: Boolean = false,
    val hypnosisBgType: Int = 0,
    val hypnosisUiVisible: Boolean = true,
    // 噪音生成
    val noiseActive: Boolean = false,
    val noiseType: String = "WHITE",
    val noiseVolume: Float = 0.3f,
    // 双耳节拍
    val binauralVolume: Float = 0.4f,
    // 3D空间音效
    val spatialMode: String = "OFF",
    // 场景
    val scenes: List<SceneEntity> = emptyList(),
    // 书签
    val bookmarks: List<BookmarkEntity> = emptyList(),
    // 触觉反馈
    val hapticEnabled: Boolean = false,
    // 环境音
    val ambientAudios: List<String> = emptyList(),
    val selectedAmbientPath: String? = null
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlayViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playerManager: PlayerManager,
    private val audioRepository: AudioRepository,
    private val settingsRepository: SettingsRepository,
    private val binauralBeatEngine: BinauralBeatEngine,
    private val audioVisualizerController: AudioVisualizerController,
    private val noiseGenerator: NoiseGenerator,
    private val spatialAudioController: SpatialAudioController,
    private val hapticFeedbackController: HapticFeedbackController,
    private val database: com.asmrhelper.data.local.db.AsmrDatabase,
    private val sceneRepository: SceneRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val equalizerController: EqualizerController,
    private val sceneEffectsController: SceneEffectsController,
    private val v3ReverbController: V3ReverbController,
    private val musicSourceManager: MusicSourceManager,
    private val remoteFavoritesStore: RemoteFavoritesStore,
    private val audioDeviceMonitor: AudioDeviceMonitor,
    private val songNoteStore: SongNoteStore,
    private val playStatRepository: PlayStatRepository
) : ViewModel() {

    internal val studio by lazy {
        com.asmrhelper.ui.studio.Studio(context, this, playerManager, database, settingsRepository, viewModelScope)
    }
    private val _uiState = MutableStateFlow(PlayUiState())
    val uiState: StateFlow<PlayUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var pomodoroJob: Job? = null
    private var hypnosisUiJob: Job? = null

    // Volume trigger
    private val _triggerEffect = MutableSharedFlow<TriggerEffectConfig>(extraBufferCapacity = 2)
    val triggerEffect: SharedFlow<TriggerEffectConfig> = _triggerEffect
    private var lastTriggerMs: Long = 0L
    private var lastHapticMs: Long = 0L

    // Settings: visualizer and volume trigger
    private val _visualizerEnabled = MutableStateFlow(false)
    val visualizerEnabled: StateFlow<Boolean> = _visualizerEnabled

    // Equalizer
    val eqBandLevels: StateFlow<List<Float>> = equalizerController.bandLevels
    val eqEnabled: StateFlow<Boolean> = equalizerController.isEnabled
    val eqCurrentPreset: StateFlow<String> = equalizerController.currentPreset

    // 歌曲笔记（歌评）：以歌曲稳定标识为键
    val songNotes: StateFlow<Map<String, String>> = songNoteStore.notes
    fun setSongNote(songKey: String, note: String) = songNoteStore.setNote(songKey, note)

    // 当前歌曲播放统计（收听次数 / 首次收听时间），随切歌实时更新。
    val currentPlayStat: StateFlow<PlayStatEntity?> = playerManager.state
        .map { it.currentAudio?.let { a -> audioSongKey(a) } }
        .distinctUntilChanged()
        .flatMapLatest { key -> if (key == null) flowOf(null) else playStatRepository.observe(key) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Ambiance effects (particles + glow)
    private val _ambianceEffectsEnabled = MutableStateFlow(true)
    val ambianceEffectsEnabled: StateFlow<Boolean> = _ambianceEffectsEnabled

    private val _volumeTriggerEnabled = MutableStateFlow(false)
    val volumeTriggerEnabled: StateFlow<Boolean> = _volumeTriggerEnabled
    private val _volumeThreshold = MutableStateFlow(70)
    val volumeThreshold: StateFlow<Int> = _volumeThreshold
    private val _hapticThreshold = MutableStateFlow(40)
    val hapticThreshold: StateFlow<Int> = _hapticThreshold

    // 小游戏浮层（ASMR 界面）：提升到 ViewModel，供 AsmrNavHost 在模式切换按钮之上叠加渲染。
    private val _activeGame = MutableStateFlow<MiniGame?>(null)
    val activeGame: StateFlow<MiniGame?> = _activeGame

    fun setActiveGame(game: MiniGame?) {
        _activeGame.value = game
    }
    private val _triggerColor = MutableStateFlow(0xFFFFFFFFL)
    private val _triggerEmoji = MutableStateFlow("")
    private val _triggerAnimType = MutableStateFlow(0)
    private val _triggerParticleCount = MutableStateFlow(16)
    private val _triggerCooldownMs = MutableStateFlow(1000)
    private val _fftMagnitudes = MutableStateFlow<FloatArray?>(null)
    val fftMagnitudes: StateFlow<FloatArray?> = _fftMagnitudes
    val waveformBytes: StateFlow<ByteArray?> = audioVisualizerController.waveformBytes
    val triggerParticleCount: StateFlow<Int> = _triggerParticleCount
    val triggerCooldownMs: StateFlow<Int> = _triggerCooldownMs

    // ── 播放模式（ASMR / MUSIC）─────────────────────────
    val playbackMode: StateFlow<Int> = settingsRepository.getPlaybackMode()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setPlaybackMode(mode: Int) {
        viewModelScope.launch { settingsRepository.setPlaybackMode(mode) }
    }

    // ── 播放页风格（沉浸 0 / 正常 1）───────────────────
    val musicPlayStyle: StateFlow<Int> = settingsRepository.getMusicPlayStyle()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setMusicPlayStyle(style: Int) {
        viewModelScope.launch { settingsRepository.setMusicPlayStyle(style) }
    }

    // ── 播放页背景模式 ──────────────────────────────────
    val backgroundMode: StateFlow<PlaybackBackgroundMode> = settingsRepository.getPlaybackBackgroundMode()
        .map { runCatching { PlaybackBackgroundMode.valueOf(it) }.getOrDefault(PlaybackBackgroundMode.BLURRED_COVER) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlaybackBackgroundMode.BLURRED_COVER)

    fun setBackgroundMode(mode: PlaybackBackgroundMode) {
        viewModelScope.launch { settingsRepository.setPlaybackBackgroundMode(mode.name) }
    }

    // ── 播放页背景反差模式 ──────────────────────────────
    val backgroundContrastMode: StateFlow<Boolean> = settingsRepository.getBackgroundContrastMode()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setBackgroundContrastMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBackgroundContrastMode(enabled) }
    }

    // ── 外观：上传/选用背景图模糊化（应用于 ASMR 与 MUSIC 的自定义背景） ──
    val blurBackgroundImage: StateFlow<Boolean> = settingsRepository.getBlurBackgroundImage()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    /** 当前连接的耳机/蓝牙音响名称列表（供 MUSIC 播放页「蓝牙设备」弹窗展示）。 */
    fun connectedAudioDevices(): List<String> =
        audioDeviceMonitor.connectedAudioDevices()
            .map { it.productName?.toString()?.takeIf { n -> n.isNotBlank() } ?: context.getString(R.string.bluetooth_unnamed_device) }
            .distinct()

    // ── 音质（仅影响下一首） ────────────────────────────
    val playbackQuality: StateFlow<PlaybackQuality> = settingsRepository.getPlaybackQuality()
        .map { key -> PlaybackQuality.entries.firstOrNull { it.key == key } ?: PlaybackQuality.EXCELLENT }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlaybackQuality.EXCELLENT)

    fun setPlaybackQuality(quality: PlaybackQuality) {
        viewModelScope.launch { settingsRepository.setPlaybackQuality(quality.key) }
    }

    // ── 歌词偏移校准（±2000ms） ─────────────────────────
    val lyricOffsetMs: StateFlow<Int> = settingsRepository.getLyricOffsetMs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setLyricOffsetMs(offsetMs: Int) {
        viewModelScope.launch { settingsRepository.setLyricOffsetMs(offsetMs.coerceIn(-2000, 2000)) }
    }

    // ── 歌词展示模式（跳转/滑动）+ 显示设置 ───────────────
    val lyricsMode: StateFlow<LyricMode> = settingsRepository.getLyricsMode()
        .map { if (it == 1) LyricMode.SCROLL else LyricMode.JUMP }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LyricMode.JUMP)

    fun setLyricsMode(mode: LyricMode) {
        viewModelScope.launch { settingsRepository.setLyricsMode(if (mode == LyricMode.SCROLL) 1 else 0) }
    }

    // 滑动歌词视觉样式：0=平铺（默认），1=鱼眼
    val lyricsScrollStyle: StateFlow<LyricScrollStyle> = settingsRepository.getLyricsScrollStyle()
        .map { if (it == 1) LyricScrollStyle.FISHEYE else LyricScrollStyle.FLAT }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LyricScrollStyle.FLAT)

    fun setLyricsScrollStyle(style: LyricScrollStyle) {
        viewModelScope.launch { settingsRepository.setLyricsScrollStyle(if (style == LyricScrollStyle.FISHEYE) 1 else 0) }
    }

    // 歌词字体大小/行间距按播放页风格区分：0 = 沉浸模式（MusicPlayScreen），1 = 正常模式（MusicNormalScreen）
    val lyricsFontSizeImmersive: StateFlow<Int> = settingsRepository.getLyricsFontSize(0)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 16)
    val lyricsFontSizeNormal: StateFlow<Int> = settingsRepository.getLyricsFontSize(1)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 16)
    val lyricsShadowEnabled: StateFlow<Boolean> = settingsRepository.getLyricsShadowEnabled()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val lyricsLineSpacingImmersive: StateFlow<Float> = settingsRepository.getLyricsLineSpacing(0)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1.5f)
    val lyricsLineSpacingNormal: StateFlow<Float> = settingsRepository.getLyricsLineSpacing(1)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1.5f)
    val lyricsAlignment: StateFlow<Int> = settingsRepository.getLyricsAlignment()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // ── 歌词副文本（翻译/谐音）显示模式 ───────────────────
    val lyricCaptionMode: StateFlow<LyricCaptionMode> = settingsRepository.getLyricCaptionMode()
        .map { mode -> LyricCaptionMode.entries.firstOrNull { it.ordinal == mode } ?: LyricCaptionMode.OFF }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LyricCaptionMode.OFF)

    fun setLyricCaptionMode(mode: LyricCaptionMode) {
        viewModelScope.launch { settingsRepository.setLyricCaptionMode(mode.ordinal) }
    }

    // ── 收藏 / 快进时间：必须在 init 之前声明 ──
    // init 里的协程会立即运行并写这些 StateFlow，声明在 init 之后会导致 NPE
    private val _currentFavorite = MutableStateFlow(false)
    val currentFavorite: StateFlow<Boolean> = _currentFavorite

    // 收藏时触发心率图闪光（播放界面特效），每次收藏 +1 以触发一次动画
    private val _favoritePulse = MutableStateFlow(0L)
    val favoritePulse: StateFlow<Long> = _favoritePulse

    private val _seekTimeSeconds = MutableStateFlow(15)
    val seekTimeSeconds: StateFlow<Int> = _seekTimeSeconds

    // ── 歌词：同样必须在 init 之前声明（init 的协程会立即写） ──
    private val _lyrics = MutableStateFlow<List<WordLyricLine>>(emptyList())
    val lyrics: StateFlow<List<WordLyricLine>> = _lyrics.asStateFlow()
    private val _hasLyrics = MutableStateFlow(false)
    val hasLyrics: StateFlow<Boolean> = _hasLyrics.asStateFlow()
    private val _rawLyricsText = MutableStateFlow("")
    val rawLyricsText: StateFlow<String> = _rawLyricsText.asStateFlow()
    // 副歌词（翻译/谐音）：与主歌词时间戳对齐，仅在对应模式下展示
    private val _translatedLyrics = MutableStateFlow<List<WordLyricLine>>(emptyList())
    val translatedLyrics: StateFlow<List<WordLyricLine>> = _translatedLyrics.asStateFlow()
    private val _romanizedLyrics = MutableStateFlow<List<WordLyricLine>>(emptyList())
    val romanizedLyrics: StateFlow<List<WordLyricLine>> = _romanizedLyrics.asStateFlow()

    init {
        // 合并播放器状态、音频列表和隐私模式
        viewModelScope.launch {
            combine(
                playerManager.state,
                audioRepository.getAllAudio(),
                settingsRepository.isPrivacyMode()
            ) { playerState, audioList, isPrivacy ->
                val title = playerState.currentAudio?.title ?: ""
                Triple(playerState, audioList, if (isPrivacy) title.maskPrivacy() else title)
            }.collect { (playerState, audioList, displayTitle) ->
                _uiState.update { current ->
                    current.copy(
                        playerState = playerState,
                        audioList = audioList,
                        displayTitle = displayTitle
                    )
                }
            }
        }

        // 收集背景颜色偏好
        viewModelScope.launch {
            settingsRepository.getBgColorIndex().collect { index ->
                _uiState.update { it.copy(backgroundColorIndex = index) }
            }
        }

        viewModelScope.launch {
            playbackBackground(
                playerManager.state.map { it.currentAudio?.id },
                settingsRepository.getCurrentBgImagePath(),
                settingsRepository::observeBindingPath
            ).collect { path ->
                _uiState.update { it.copy(backgroundImagePath = path) }
            }
        }

        // 收集催眠模式设置（combine 避免竞态）
        viewModelScope.launch {
            combine(
                settingsRepository.getHypnosisModeEnabled(),
                settingsRepository.getHypnosisBackgroundType()
            ) { enabled, type ->
                enabled to type
            }.collect { (enabled, type) ->
                _uiState.update {
                    it.copy(
                        hypnosisEnabled = enabled,
                        hypnosisBgType = type,
                        hypnosisUiVisible = if (enabled) it.hypnosisUiVisible else true
                    )
                }
            }
        }

        // 收集可视化与触发设置
        viewModelScope.launch {
            settingsRepository.getAudioVisualizerEnabled().collect { _visualizerEnabled.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getVolumeTriggerEnabled().collect { _volumeTriggerEnabled.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getVolumeTriggerThreshold().collect { _volumeThreshold.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getHapticTriggerThreshold().collect { _hapticThreshold.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getVolumeTriggerColor().collect { _triggerColor.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getVolumeTriggerEmoji().collect { _triggerEmoji.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getVolumeTriggerAnimType().collect { _triggerAnimType.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getTriggerParticleCount().collect { _triggerParticleCount.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getTriggerCooldownMs().collect { _triggerCooldownMs.value = it }
        }

        // 音量触发检测（基于真实音频波形数据）
        viewModelScope.launch {
            playerManager.state.collect { state ->
                if (!_volumeTriggerEnabled.value || !state.isPlaying) return@collect
                val threshold = _volumeThreshold.value

                // Use real waveform data when available, otherwise simulated
                val waveform = audioVisualizerController.waveformBytes.value
                val volume = if (waveform != null && waveform.isNotEmpty()) {
                    var sum = 0.0
                    for (b in waveform) sum += ((b.toInt() - 128) * (b.toInt() - 128))
                    kotlin.math.sqrt(sum / waveform.size).toInt().coerceIn(0, 100)
                } else {
                    val progress = if (state.durationMs > 0) state.progressMs.toFloat() / state.durationMs else 0f
                    (50 + (kotlin.math.sin(progress * 10) * 40)).toInt()
                }

                val now = System.currentTimeMillis()
                val cooldown = _triggerCooldownMs.value.toLong()
                if (volume >= threshold && now - lastTriggerMs > cooldown) {
                    lastTriggerMs = now
                    _triggerEffect.tryEmit(
                        TriggerEffectConfig(
                            color = _triggerColor.value,
                            emoji = _triggerEmoji.value,
                            animationType = _triggerAnimType.value
                        )
                    )
                }
            }
        }

        // 监听播放结束，处理"播完当前停止"
        viewModelScope.launch {
            var wasPlaying = false
            playerManager.state.collect { state ->
                if (wasPlaying && !state.isPlaying && _uiState.value.stopAfterCurrent) {
                    _uiState.update { it.copy(stopAfterCurrent = false) }
                    playerManager.handleEvent(PlayerEvent.Pause)
                }
                wasPlaying = state.isPlaying
            }
        }

        // 收集场景列表
        viewModelScope.launch {
            sceneRepository.getAll().collect { scenes ->
                _uiState.update { it.copy(scenes = scenes) }
            }
        }

        // 收集环境音列表和选中项
        viewModelScope.launch {
            settingsRepository.getAmbientAudios().collect { audios ->
                _uiState.update { it.copy(ambientAudios = audios) }
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(selectedAmbientPath = settingsRepository.getSelectedAmbientAudio()) }
        }

        // 恢复音量阈值（限幅器/噪声门）参数到音效控制器，保证重启后仍生效
        viewModelScope.launch {
            settingsRepository.getVolumeThresholdMode().collect { sceneEffectsController.setThresholdMode(it) }
        }
        viewModelScope.launch {
            settingsRepository.getMinThresholdDb().collect { sceneEffectsController.setMinThreshold(it) }
        }
        viewModelScope.launch {
            settingsRepository.getMaxThresholdDb().collect { sceneEffectsController.setMaxThreshold(it) }
        }

        // OFF 仅渐变到零。暂停时释放，换曲导致音频会话重建时重新挂载。
        viewModelScope.launch {
            combine(playerManager.state, _uiState.map { it.spatialMode }.distinctUntilChanged()) { state, mode ->
                when {
                    !state.isPlaying -> 0
                    mode == "OFF" -> null
                    else -> playerManager.getAudioSessionId()
                }
            }.distinctUntilChanged().collect { id ->
                if (id == 0) spatialAudioController.release()
                else if (id != null) spatialAudioController.attach(id)
            }
        }

        // Attach audio visualizer when enabled (visualizer or trigger) and playing.
        // MUSIC 模式的全屏背景可视化始终需要音频数据，故播放时无条件 attach。
        viewModelScope.launch {
            combine(playerManager.state, _visualizerEnabled, _volumeTriggerEnabled, playbackMode) { state, vis, trig, mode ->
                state.isPlaying && (vis || trig || mode == PlaybackMode.MUSIC.ordinal)
            }.collect { shouldAttach ->
                if (shouldAttach && !audioVisualizerController.isActive) {
                    audioVisualizerController.attach(playerManager.getAudioSessionId())
                } else if (!shouldAttach && audioVisualizerController.isActive) {
                    audioVisualizerController.release()
                }
            }
        }

        // Collect FFT data for visualizer
        viewModelScope.launch {
            audioVisualizerController.fftMagnitudes.collect { mags ->
                _fftMagnitudes.value = mags
            }
        }

        // 监听当前音频变化，加载书签
        viewModelScope.launch {
            playerManager.state
                .map { it.currentAudio }
                .flatMapLatest { audio ->
                    if (audio != null) {
                        bookmarkRepository.getByAudioId(audio.id)
                    } else {
                        flowOf(emptyList())
                    }
                }
                .collect { bookmarks ->
                    _uiState.update { it.copy(bookmarks = bookmarks) }
                }
        }

        // 触觉反馈：音量触发（阈值驱动，阈值来自 设置 → 音频特效 → 触觉触发阈值）
        viewModelScope.launch {
            playerManager.state.collect { state ->
                if (!_uiState.value.hapticEnabled || !state.isPlaying) {
                    hapticFeedbackController.stopSync()
                    return@collect
                }
                val threshold = _hapticThreshold.value

                // 用真实波形估算当前音量（与可视化触发特效一致）
                val waveform = audioVisualizerController.waveformBytes.value
                val volume = if (waveform != null && waveform.isNotEmpty()) {
                    var sum = 0.0
                    for (b in waveform) sum += ((b.toInt() - 128) * (b.toInt() - 128))
                    kotlin.math.sqrt(sum / waveform.size).toInt().coerceIn(0, 100)
                } else {
                    val progress = if (state.durationMs > 0) state.progressMs.toFloat() / state.durationMs else 0f
                    (50 + (kotlin.math.sin(progress * 10) * 40)).toInt()
                }

                val now = System.currentTimeMillis()
                if (volume >= threshold && now - lastHapticMs > 300L) {
                    lastHapticMs = now
                    hapticFeedbackController.pulseOnce()
                }
            }
        }

        // Load ambiance effects preference reactively
        viewModelScope.launch {
            settingsRepository.getPlayEffectsEnabledFlow().collect { enabled ->
                _ambianceEffectsEnabled.value = enabled
            }
        }

        // 加载快进/快退时间设置
        viewModelScope.launch {
            settingsRepository.getSeekTimeSeconds().collect { seconds ->
                _seekTimeSeconds.value = seconds
            }
        }

        // 监听当前音频变化，同步收藏状态。
        // distinctUntilChanged：只在切歌时同步，避免 200ms 的进度 tick 用
        // 缓存的 isFavorite 反复覆盖用户刚点击的收藏状态（收藏回弹）。
        viewModelScope.launch {
            playerManager.state
                .map { it.currentAudio }
                .distinctUntilChanged()
                .collect { audio ->
                    _currentFavorite.value = when {
                        audio == null -> false
                        audio.isRemoteSong() -> remoteFavoritesStore.isFavorite(
                            audio.sourceId, audio.sourceSongId ?: audio.id.toString()
                        )
                        else -> audio.isFavorite
                    }
                }
        }

        // 监听当前音频变化，加载并解析歌词
        viewModelScope.launch {
            playerManager.state
                .map { it.currentAudio }
                .distinctUntilChanged()
                .collect { audio -> loadLyricsFor(audio) }
        }

        // 播放统计：每首新歌开始播放时记一次收听（暂停/续播不重复计数）。
        viewModelScope.launch {
            var lastCountedKey: String? = null
            playerManager.state.collect { state ->
                val audio = state.currentAudio
                if (audio == null) {
                    lastCountedKey = null
                    return@collect
                }
                val key = audioSongKey(audio)
                if (state.isPlaying && key != lastCountedKey) {
                    lastCountedKey = key
                    playStatRepository.recordListen(key, audio.title, audio.artist, System.currentTimeMillis())
                }
            }
        }
    }

    private fun loadLyricsFor(audio: Audio?) {
        viewModelScope.launch {
            if (audio == null) {
                _lyrics.value = emptyList()
                _hasLyrics.value = false
                _rawLyricsText.value = ""
                _translatedLyrics.value = emptyList()
                _romanizedLyrics.value = emptyList()
                return@launch
            }
            if (audio.isRemoteSong()) {
                val source = musicSourceManager.sourceForId(audio.sourceId)
                if (source == null) {
                    _lyrics.value = emptyList()
                    _hasLyrics.value = false
                    _rawLyricsText.value = ""
                    _translatedLyrics.value = emptyList()
                    _romanizedLyrics.value = emptyList()
                } else {
                    source.getLyric(audio.sourceSongId ?: audio.id.toString()).collect { remote ->
                        val lines = remote.toWordLyricLines()
                        _lyrics.value = lines
                        _hasLyrics.value = lines.isNotEmpty()
                        _rawLyricsText.value = remote.rawText
                        _translatedLyrics.value = remote.translatedLines.toSecondaryWordLines()
                        _romanizedLyrics.value = remote.romanizedLines.toSecondaryWordLines()
                    }
                }
            } else {
                val text = withContext(Dispatchers.IO) { LyricsStore.loadLyrics(context, audio.filePath) }
                val lines = if (text.isNullOrBlank()) emptyList() else LrcParser.parse(text).toWordLyricLines()
                _lyrics.value = lines
                _hasLyrics.value = lines.isNotEmpty()
                _rawLyricsText.value = text ?: ""
                _translatedLyrics.value = emptyList()
                _romanizedLyrics.value = emptyList()
            }
        }
    }

    /** 保存当前音频的歌词并立即刷新显示。 */
    fun saveLyrics(text: String) {
        val audio = uiState.value.playerState.currentAudio ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { LyricsStore.saveLyrics(context, audio.filePath, text) }
            val lines = LrcParser.parse(text).toWordLyricLines()
            _lyrics.value = lines
            _hasLyrics.value = lines.isNotEmpty()
            _rawLyricsText.value = text
        }
    }

    fun setAmbianceEffectsEnabled(enabled: Boolean) {
        _ambianceEffectsEnabled.value = enabled
        viewModelScope.launch { settingsRepository.setPlayEffectsEnabled(enabled) }
    }

    fun play(audio: Audio) {
        viewModelScope.launch {
            val resolved = resolveRemoteUrl(audio)
            playerManager.handleEvent(PlayerEvent.Play(resolved, uiState.value.audioList))
        }
    }

    fun playPlaylist(audios: List<Audio>) {
        viewModelScope.launch {
            // 在线歌曲流地址会过期，播前并发解析；本地文件原样保留
            val resolved = audios.map { async { resolveRemoteUrl(it) } }.awaitAll()
            resolved.firstOrNull()?.let { audio ->
                playerManager.handleEvent(PlayerEvent.Play(audio, resolved))
            }
        }
    }

    /** 在指定队列中播放某首：以该队列为播放队列，点的那首定位其中（用于歌单内点歌）。 */
    fun playInQueue(audio: Audio, queue: List<Audio>) {
        viewModelScope.launch {
            val resolved = queue.map { async { resolveRemoteUrl(it) } }.awaitAll()
            // 在解析后的队列里定位被点的歌曲；本地按 filePath，远程按稳定 id 兜底。
            val tapped = resolved.firstOrNull {
                it.filePath == audio.filePath || (audio.id != 0L && it.id == audio.id)
            } ?: resolveRemoteUrl(audio)
            playerManager.handleEvent(PlayerEvent.Play(tapped, resolved))
        }
    }

    /** 歌曲稳定标识：远程用 sourceId:songId，本地用 filePath。播放统计/歌评共用。 */
    private fun audioSongKey(audio: Audio): String =
        if (audio.isRemoteSong()) "remote:${audio.sourceId}:${audio.sourceSongId ?: audio.id}"
        else "local:${audio.filePath}"

    /** 在线歌曲 → 重新解析流 URL 作为 filePath；本地歌曲/解析失败原样返回。 */
    private suspend fun resolveRemoteUrl(audio: Audio): Audio {
        if (!audio.isRemoteSong()) return audio
        val source = musicSourceManager.sourceForId(audio.sourceId) ?: return audio
        val songId = audio.sourceSongId ?: audio.id.toString()
        val url = runCatching {
            source.getSongUrl(songId, settingsRepository.getPlaybackQuality().first()).first()
        }.getOrDefault("")
        return if (url.isBlank()) audio else audio.copy(filePath = url)
    }

    /** Load the last-played audio info for shortcut resume / widget. */
    fun loadLastPlayback(): Audio? = playerManager.loadLastPlayback()

    val eqBandFrequencies get() = equalizerController.bandFrequencies
    fun saveCustomEqPreset(name: String) = equalizerController.saveCustomPreset(name)
    fun loadCustomEqPreset(): EqPreset? = equalizerController.loadCustomPreset()
    fun setEqBand(band: Int, levelDb: Float) = equalizerController.setBandLevel(band, levelDb)
    fun resetEq() = equalizerController.reset()
    fun applyEqPreset(preset: EqPreset) = equalizerController.applyPreset(preset)

    fun togglePlayPause() {
        studio.record("touch")
        val event = if (uiState.value.playerState.isPlaying && !playerManager.pausingMain) PlayerEvent.Pause
        else PlayerEvent.Resume
        playerManager.handleEvent(event)
    }

    /** 彻底停止：停止播放、释放音频焦点、关闭前台服务与通知栏。 */
    fun stopPlayback() = playerManager.stopPlaybackAndService()

    fun seekTo(positionMs: Long) {
        studio.record("touch")
        playerManager.handleEvent(PlayerEvent.SeekTo(positionMs))
    }

    fun next() = playerManager.handleEvent(PlayerEvent.Next)
    fun previous() = playerManager.handleEvent(PlayerEvent.Previous)
    fun setLoopMode(mode: LoopMode) = playerManager.handleEvent(PlayerEvent.SetLoopMode(mode))

    /** 快进（时长可在设置中配置，默认 15 秒） */
    fun forward15s() {
        val seconds = _seekTimeSeconds.value
        val current = uiState.value.playerState.progressMs
        val duration = uiState.value.playerState.durationMs
        val delta = seconds * 1000L
        val target = (current + delta).coerceAtMost(if (duration > 0) duration else current + delta)
        playerManager.handleEvent(PlayerEvent.SeekTo(target))
    }

    /** 快退（时长可在设置中配置，默认 15 秒） */
    fun rewind15s() {
        val seconds = _seekTimeSeconds.value
        val current = uiState.value.playerState.progressMs
        playerManager.handleEvent(PlayerEvent.SeekTo((current - seconds * 1000L).coerceAtLeast(0L)))
    }

    fun toggleFavorite() {
        val audio = uiState.value.playerState.currentAudio ?: return
        val newFav = !_currentFavorite.value
        _currentFavorite.value = newFav
        if (newFav) _favoritePulse.value++
        viewModelScope.launch {
            if (audio.isRemoteSong()) {
                remoteFavoritesStore.setFavorite(
                    audio.sourceId, audio.sourceSongId ?: audio.id.toString(), newFav
                )
            } else {
                audioRepository.updateFavorite(audio.id, newFav)
            }
        }
    }

    // ── 变速变调 ───────────────────────────────────────
    private val _playbackSpeed = MutableStateFlow(1f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed
    private val _playbackPitch = MutableStateFlow(1f)
    val playbackPitch: StateFlow<Float> = _playbackPitch

    fun setPlaybackSpeed(speed: Float) {
        _playbackSpeed.value = speed
        playerManager.setPlaybackSpeed(speed)
    }

    fun setPlaybackPitch(pitch: Float) {
        _playbackPitch.value = pitch
        playerManager.setPlaybackPitch(pitch)
    }

    // ── 切片 ───────────────────────────────────────────
    fun setSlice(startMs: Long, endMs: Long) = playerManager.setSlice(startMs, endMs)
    fun clearSlice() = playerManager.clearSlice()

    fun cycleLoopMode() {
        val nextMode = when (uiState.value.playerState.loopMode) {
            LoopMode.NONE -> LoopMode.LIST
            LoopMode.LIST -> LoopMode.SINGLE
            LoopMode.SINGLE -> LoopMode.SHUFFLE
            LoopMode.SHUFFLE -> LoopMode.NONE
        }
        playerManager.handleEvent(PlayerEvent.SetLoopMode(nextMode))
    }

    fun toggleBackground() {
        // If background is not playing and we have a selected ambient, start it
        val selectedPath = _uiState.value.selectedAmbientPath
        if (!_uiState.value.playerState.isBackgroundPlaying && selectedPath != null) {
            val builtIn = AmbientSource.BUILT_IN.firstOrNull { it.sourcePath == selectedPath }
            if (builtIn != null) playBuiltInAmbient(builtIn) else setBackgroundAudio(selectedPath)
        } else {
            playerManager.handleEvent(PlayerEvent.ToggleBackground)
        }
    }

    fun setBackgroundAudio(filePath: String) =
        playerManager.handleEvent(PlayerEvent.SetBackgroundAudio(filePath))

    fun toggleAmbientLoop() {
        val next = !_uiState.value.playerState.ambientLoopEnabled
        playerManager.handleEvent(PlayerEvent.SetAmbientLoop(next))
    }

    fun selectAmbientAudio(path: String?) {
        viewModelScope.launch {
            settingsRepository.setSelectedAmbientAudio(path)
            _uiState.update { it.copy(selectedAmbientPath = path) }
            if (path != null) {
                setBackgroundAudio(path)
            } else {
                playerManager.stopBackground()
            }
        }
    }

    /** Built-in ambient sources always available. */
    fun getBuiltInAmbients(): List<AmbientSource> = AmbientSource.BUILT_IN

    /** Play a built-in ambient from res/raw. Copies to cache on first use. */
    fun playBuiltInAmbient(source: AmbientSource) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val resId = settingsRepository.getBuiltInResId(source.sourcePath)
                if (resId == 0) return@launch

                val cacheFile = java.io.File(context.cacheDir, source.sourcePath.substringAfter("builtin:"))
                // Atomic write: write to a temp file then rename to avoid corrupt
                // cache persisting forever if the app is killed mid-write.
                if (!cacheFile.exists() || cacheFile.length() == 0L) {
                    val tmpFile = java.io.File(context.cacheDir, "${cacheFile.name}.tmp")
                    try {
                        context.resources.openRawResource(resId).use { input ->
                            java.io.FileOutputStream(tmpFile).use { output ->
                                input.copyTo(output)
                                output.flush()
                                output.fd.sync()
                            }
                        }
                        tmpFile.renameTo(cacheFile)
                    } catch (e: Exception) {
                        tmpFile.delete()
                        cacheFile.delete()
                        return@launch
                    }
                }

                withContext(Dispatchers.Main) {
                    playerManager.handleEvent(
                        PlayerEvent.SetBackgroundAudio(cacheFile.absolutePath)
                    )
                    _uiState.update { it.copy(selectedAmbientPath = source.sourcePath) }
                }
            } catch (_: Exception) { }
        }
    }

    fun setTimerSeconds(totalSeconds: Int) {
        cancelTimer()
        studio.stopSchedule()
        studio.record("start")
        val minutes = totalSeconds / 60
        val totalMs = totalSeconds * 1000L
        _uiState.update { it.copy(timerMinutes = minutes, timerRemainingMs = totalMs, timerActive = true) }
        timerJob = viewModelScope.launch {
            while (_uiState.value.timerRemainingMs > 0) {
                delay(1000L)
                _uiState.update { current ->
                    val remaining = (current.timerRemainingMs - 1000L).coerceAtLeast(0L)
                    current.copy(timerRemainingMs = remaining)
                }
            }
            _uiState.update { it.copy(timerActive = false, timerMinutes = 0, timerRemainingMs = 0L) }
            studio.record("end")
            playerManager.handleEvent(PlayerEvent.Pause)
        }
    }

    @Deprecated("Use setTimerSeconds", ReplaceWith("setTimerSeconds(minutes * 60)"))
    fun setTimer(minutes: Int) = setTimerSeconds(minutes * 60)

    fun cancelTimer() {
        studio.cancelNight()
        timerJob?.cancel()
        timerJob = null
        _uiState.update { it.copy(timerMinutes = 0, timerRemainingMs = 0L, timerActive = false) }
    }

    fun toggleStopAfterCurrent() {
        _uiState.update { it.copy(stopAfterCurrent = !it.stopAfterCurrent) }
    }

    // ── 番茄钟 ──────────────────────────────────────────

    fun startPomodoro(focusMin: Int = 25, breakMin: Int = 5) {
        cancelPomodoro()
        val totalMs = focusMin * 60 * 1000L
        val cycle = _uiState.value.pomodoroCycle + 1
        _uiState.update {
            it.copy(
                pomodoroActive = true,
                pomodoroIsFocus = true,
                pomodoroCycle = cycle,
                pomodoroRemainingMs = totalMs,
                pomodoroFocusMinutes = focusMin,
                pomodoroBreakMinutes = breakMin
            )
        }
        runPomodoroPhase()
    }

    fun cancelPomodoro() {
        pomodoroJob?.cancel()
        pomodoroJob = null
        _uiState.update {
            it.copy(
                pomodoroActive = false,
                pomodoroIsFocus = true,
                pomodoroCycle = 0,
                pomodoroRemainingMs = 0L
            )
        }
    }

    fun updatePomodoroCustomFocus(minutes: Int) {
        _uiState.update { it.copy(pomodoroCustomFocusMin = minutes.coerceIn(1, 120)) }
    }

    fun updatePomodoroCustomBreak(minutes: Int) {
        _uiState.update { it.copy(pomodoroCustomBreakMin = minutes.coerceIn(1, 30)) }
    }

    private fun runPomodoroPhase() {
        pomodoroJob = viewModelScope.launch {
            while (_uiState.value.pomodoroRemainingMs > 0) {
                delay(1000L)
                _uiState.update { current ->
                    val remaining = (current.pomodoroRemainingMs - 1000L).coerceAtLeast(0L)
                    current.copy(pomodoroRemainingMs = remaining)
                }
            }
            // Phase ended, switch focus ↔ break
            val state = _uiState.value
            if (state.pomodoroIsFocus) {
                // Focus done → break
                val breakMs = state.pomodoroBreakMinutes * 60 * 1000L
                _uiState.update {
                    it.copy(pomodoroIsFocus = false, pomodoroRemainingMs = breakMs)
                }
            } else {
                // Break done → next focus
                val focusMs = state.pomodoroFocusMinutes * 60 * 1000L
                _uiState.update {
                    it.copy(
                        pomodoroIsFocus = true,
                        pomodoroCycle = it.pomodoroCycle + 1,
                        pomodoroRemainingMs = focusMs
                    )
                }
            }
            runPomodoroPhase()
        }
    }

    fun toggleBinaural(preset: BinauralPreset) {
        if (_uiState.value.binauralActive && _uiState.value.binauralPreset == preset) {
            binauralBeatEngine.stop()
            _uiState.update { it.copy(binauralActive = false, binauralPreset = null) }
        } else {
            binauralBeatEngine.start(preset.baseFrequency, preset.beatFrequency)
            _uiState.update { it.copy(binauralActive = true, binauralPreset = preset) }
        }
    }

    fun stopBinaural() {
        binauralBeatEngine.stop()
        _uiState.update { it.copy(binauralActive = false, binauralPreset = null) }
    }

    fun showHypnosisUi() {
        if (!_uiState.value.hypnosisEnabled) return
        _uiState.update { it.copy(hypnosisUiVisible = true) }
        hypnosisUiJob?.cancel()
        hypnosisUiJob = viewModelScope.launch {
            delay(5000L)
            _uiState.update { it.copy(hypnosisUiVisible = false) }
        }
    }

    // ── 噪音生成 ──────────────────────────────────────────

    fun toggleNoise(type: NoiseType = NoiseType.WHITE) {
        if (_uiState.value.noiseActive && noiseGenerator.currentType == type) {
            noiseGenerator.stop()
            _uiState.update { it.copy(noiseActive = false) }
        } else {
            noiseGenerator.start(type)
            _uiState.update { it.copy(noiseActive = true, noiseType = type.name) }
        }
    }

    fun stopNoise() {
        noiseGenerator.stop()
        _uiState.update { it.copy(noiseActive = false) }
    }

    fun setNoiseVolume(vol: Float) {
        noiseGenerator.updateVolume(vol)
        _uiState.update { it.copy(noiseVolume = vol) }
    }
    fun setBinauralVolume(vol: Float) {
        binauralBeatEngine.updateVolume(vol)
        _uiState.update { it.copy(binauralVolume = vol) }
    }

    // ── 3D空间音效 ────────────────────────────────────────

    fun cycleSpatialMode() {
        val next = when (SpatialMode.valueOf(_uiState.value.spatialMode)) {
            SpatialMode.OFF -> SpatialMode.D3
            SpatialMode.D3 -> SpatialMode.SWEEP
            SpatialMode.SWEEP -> SpatialMode.CIRCLE
            SpatialMode.CIRCLE -> SpatialMode.WIDE
            SpatialMode.WIDE -> SpatialMode.OFF
        }
        spatialAudioController.setMode(next)
        _uiState.update { it.copy(spatialMode = next.name) }
    }

    fun stopSpatial() {
        spatialAudioController.setMode(SpatialMode.OFF)
        _uiState.update { it.copy(spatialMode = "OFF") }
    }

    // ── 场景效果 ──────────────────────────────────────────
    val currentSceneEffect: StateFlow<SceneEffect> = sceneEffectsController.currentScene
    val loudnessGain: StateFlow<Int> = sceneEffectsController.loudnessGain

    // ── V3 混响（正常模式均衡器，独立于场景效果）──────────
    val currentV3Reverb: StateFlow<V3ReverbPreset> = v3ReverbController.currentPreset
    fun applyV3Reverb(preset: V3ReverbPreset) = v3ReverbController.apply(preset)

    fun applySceneEffect(scene: SceneEffect) = sceneEffectsController.applyScene(scene)
    fun setLoudnessGain(gainDbX100: Int) = sceneEffectsController.setLoudnessGain(gainDbX100)

    // ── 音量阈值（响度模式 / 阈值模式）────────────────────
    // 响度模式由 sceneEffectsController.setLoudnessGain 实现；
    // 阈值模式的压缩器 DSP 尚未落地，仅持久化设置供 UI 与未来扩展。
    val volumeThresholdMode: StateFlow<Int> = settingsRepository.getVolumeThresholdMode()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val minThresholdDb: StateFlow<Int> = settingsRepository.getMinThresholdDb()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), -40)
    val maxThresholdDb: StateFlow<Int> = settingsRepository.getMaxThresholdDb()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), -10)

    fun setVolumeThresholdMode(mode: Int) {
        viewModelScope.launch {
            settingsRepository.setVolumeThresholdMode(mode)
            sceneEffectsController.setThresholdMode(mode)
        }
    }
    fun setMinThresholdDb(db: Int) {
        viewModelScope.launch {
            settingsRepository.setMinThresholdDb(db)
            sceneEffectsController.setMinThreshold(db)
        }
    }
    fun setMaxThresholdDb(db: Int) {
        viewModelScope.launch {
            settingsRepository.setMaxThresholdDb(db)
            sceneEffectsController.setMaxThreshold(db)
        }
    }

    // ── 立体声高级调节 ────────────────────────────────────
    val stereoBalance: StateFlow<Float> = spatialAudioController.balanceValue

    fun setStereoBalance(value: Float) = spatialAudioController.setBalance(value)
    fun setStereoDistance(strength: Int) = spatialAudioController.setDistance(strength)
    val surroundSpeed = spatialAudioController.speed
    fun setSurroundSpeed(speed: Float) = spatialAudioController.setSurroundSpeed(speed)

    // ── 淡入淡出 ──────────────────────────────────────────

    fun fadeOut(durationMs: Long = 3000L) {
        playerManager.handleEvent(PlayerEvent.FadeOut(durationMs))
    }

    fun fadeIn(durationMs: Long = 3000L) {
        playerManager.handleEvent(PlayerEvent.FadeIn(durationMs))
    }

    // ── 场景 ───────────────────────────────────────────────

    fun saveCurrentScene(name: String) {
        val state = _uiState.value
        viewModelScope.launch {
            val scene = SceneEntity(
                name = name,
                audioFilePath = state.playerState.currentAudio?.filePath ?: "",
                bgColorIndex = state.backgroundColorIndex,
                binauralPresetName = state.binauralPreset?.id ?: "",
                timerMinutes = state.timerMinutes,
                noiseType = state.noiseType,
                spatialMode = state.spatialMode,
                visualizerEnabled = _visualizerEnabled.value
            )
            sceneRepository.save(scene)
        }
    }

    fun applyScene(scene: SceneEntity) {
        viewModelScope.launch {
            // Play audio if specified — use stable id from filePath hash
            if (scene.audioFilePath.isNotEmpty()) {
                val fileName = scene.audioFilePath.substringAfterLast('/')
                val audio = Audio(
                    id = scene.audioFilePath.hashCode().toLong(),
                    title = fileName,
                    artist = "",
                    filePath = scene.audioFilePath,
                    durationMs = 0L,
                    isFavorite = false
                )
                play(audio)
            }

            delay(300L) // let player init before applying other settings
            applySceneSettings(scene)
        }
    }

    private suspend fun applySceneSettings(scene: SceneEntity) {
        // Apply background color
        viewModelScope.launch {
            settingsRepository.setBgColorIndex(scene.bgColorIndex)
        }
        // Apply binaural
        if (scene.binauralPresetName.isNotEmpty()) {
            BinauralPreset.PRESETS.find { it.id == scene.binauralPresetName }?.let {
                toggleBinaural(it)
            }
        }
        // Apply timer
        if (scene.timerMinutes > 0) {
            setTimerSeconds(scene.timerMinutes * 60)
        }
        // Apply noise (only if scene has a non-default noise type)
        if (scene.noiseType.isNotEmpty() && scene.noiseType != "WHITE") {
            try {
                toggleNoise(NoiseType.valueOf(scene.noiseType))
            } catch (_: Exception) {}
        } else if (_uiState.value.noiseActive && scene.noiseType.isEmpty()) {
            stopNoise()
        }
        // Apply spatial
        if (scene.spatialMode.isNotEmpty()) {
            try {
                spatialAudioController.setMode(SpatialMode.valueOf(scene.spatialMode))
                _uiState.update { it.copy(spatialMode = scene.spatialMode) }
            } catch (_: Exception) {}
        }
        // Apply visualizer
        viewModelScope.launch {
            settingsRepository.setAudioVisualizerEnabled(scene.visualizerEnabled)
        }
    }

    fun deleteScene(scene: SceneEntity) {
        viewModelScope.launch { sceneRepository.delete(scene) }
    }

    // ── 书签 ───────────────────────────────────────────────

    fun addBookmark(name: String) {
        studio.record("bookmark")
        val audio = _uiState.value.playerState.currentAudio ?: return
        viewModelScope.launch {
            bookmarkRepository.save(
                BookmarkEntity(
                    audioId = audio.id,
                    name = name,
                    positionMs = _uiState.value.playerState.progressMs
                )
            )
        }
    }

    fun deleteBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch { bookmarkRepository.delete(bookmark) }
    }

    fun jumpToBookmark(positionMs: Long) {
        seekTo(positionMs)
    }

    // ── 触觉反馈 ──────────────────────────────────────────

    fun toggleHaptic() {
        val next = !_uiState.value.hapticEnabled
        _uiState.update { it.copy(hapticEnabled = next) }
        hapticFeedbackController.enabled = next
        // State collector in init handles startSync/stopSync reactively
    }

    fun setHapticIntensity(intensity: Float) {
        hapticFeedbackController.intensity = intensity.coerceIn(0f, 1f)
    }

    override fun onCleared() {
        studio.stopSchedule()
        playerManager.mixer.stop(true)
        super.onCleared()
        hypnosisUiJob?.cancel()
        noiseGenerator.stop()
        audioVisualizerController.release()
        spatialAudioController.release()
        hapticFeedbackController.release()
        binauralBeatEngine.stop()
    }
}

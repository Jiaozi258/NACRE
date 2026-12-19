package com.asmrhelper.ui.settings

import com.asmrhelper.player.PlaybackFade
import android.content.Context
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.Coil
import com.asmrhelper.R
import com.asmrhelper.data.music.MusicSourceManager
import com.asmrhelper.domain.model.LoopMode
import com.asmrhelper.domain.model.music.MusicLogin
import com.asmrhelper.domain.music.MusicSource
import com.asmrhelper.domain.music.SourceConfig
import com.asmrhelper.domain.repository.AudioRepository
import com.asmrhelper.domain.repository.PlaylistRepository
import com.asmrhelper.domain.repository.SettingsRepository
import com.asmrhelper.player.SceneEffectsController
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@OptIn(coil.annotation.ExperimentalCoilApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val audioRepository: AudioRepository,
    private val playlistRepository: PlaylistRepository,
    private val sceneEffectsController: SceneEffectsController,
    private val musicSourceManager: MusicSourceManager,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val prefs = context.getSharedPreferences("asmr_settings", Context.MODE_PRIVATE)

    // ── 隐私模式 ──────────────────────────────────────────

    val isPrivacyMode: StateFlow<Boolean> = settingsRepository.isPrivacyMode()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setPrivacyMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPrivacyMode(enabled)
        }
    }

    // ── 默认循环模式 ──────────────────────────────────────

    private val _loopMode = kotlinx.coroutines.flow.MutableStateFlow(getLoopModeFromPrefs())
    val loopMode: StateFlow<LoopMode> = _loopMode

    fun setLoopMode(mode: LoopMode) {
        _loopMode.value = mode
        prefs.edit().putInt("default_loop_mode", mode.ordinal).apply()
    }

    private fun getLoopModeFromPrefs(): LoopMode {
        val ordinal = prefs.getInt("default_loop_mode", 0)
        return LoopMode.entries.getOrElse(ordinal) { LoopMode.NONE }
    }

    // ── 背景颜色 ──────────────────────────────────────────

    val bgColorIndex: StateFlow<Int> = settingsRepository.getBgColorIndex()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val globalImage = settingsRepository.getCurrentBgImagePath()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun selectBackgroundColor(index: Int) {
        viewModelScope.launch {
            settingsRepository.setBgColorIndex(index)
            settingsRepository.setCurrentBgImagePath(null)
        }
    }

    fun cycleBgColor() {
        viewModelScope.launch {
            val next = (bgColorIndex.value + 1) % bgColorOptions.size
            settingsRepository.setBgColorIndex(next)
            settingsRepository.setCurrentBgImagePath(null) // clear background image when switching to solid color
        }
    }

    // ── 数据库统计 ────────────────────────────────────────

    val audioCount: StateFlow<Int> = audioRepository.getAllAudio()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val playlistCount: StateFlow<Int> = playlistRepository.getAllPlaylists()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // ── 主题色预设 ──────────────────────────────────────

    val themePresetOrdinal: StateFlow<Int> = settingsRepository.getThemePresetOrdinal()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setThemePresetOrdinal(ordinal: Int) {
        viewModelScope.launch {
            settingsRepository.setThemePresetOrdinal(ordinal)
        }
    }

    // ── 主题模式（跟随系统/浅色/深色） ─────────────────

    val themeMode: StateFlow<Int> = settingsRepository.getThemeMode()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setThemeMode(mode: Int) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    // ── 播放页背景反差模式 ─────────────────────────────

    val backgroundContrastMode: StateFlow<Boolean> = settingsRepository.getBackgroundContrastMode()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setBackgroundContrastMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setBackgroundContrastMode(enabled)
        }
    }

    // ── 应用语言（跟随系统/中文/英文） ─────────────────

    val appLanguage: StateFlow<Int> = settingsRepository.getAppLanguage()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setAppLanguage(mode: Int) {
        viewModelScope.launch {
            settingsRepository.setAppLanguage(mode)
        }
    }

    // ── 缓存管理 ──────────────────────────────────────────

    fun clearImageCache(onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = try {
                Coil.imageLoader(context).diskCache?.clear()
                true
            } catch (e: Exception) {
                false
            }
            withContext(Dispatchers.Main) { onResult(success) }
        }
    }

    fun clearAudioCache(onResult: (String) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val msg = try {
                Coil.imageLoader(context).diskCache?.clear()
                Coil.imageLoader(context).memoryCache?.clear()
                context.getString(R.string.settings_cache_cleared)
            } catch (e: Exception) {
                context.getString(R.string.settings_clear_failed) + ": ${e.message}"
            }
            withContext(Dispatchers.Main) { onResult(msg) }
        }
    }

    // ── 环境音管理 ──────────────────────────────────────

    val ambientAudios: StateFlow<List<String>> = settingsRepository.getAmbientAudios()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addAmbientAudio(path: String) {
        viewModelScope.launch { settingsRepository.addAmbientAudio(path) }
    }

    fun removeAmbientAudio(path: String) {
        viewModelScope.launch { settingsRepository.removeAmbientAudio(path) }
    }

    private val _selectedAmbient = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val selectedAmbient: StateFlow<String?> = _selectedAmbient

    init {
        viewModelScope.launch {
            _selectedAmbient.value = settingsRepository.getSelectedAmbientAudio()
        }
    }

    fun selectAmbient(path: String?) {
        _selectedAmbient.value = path
        viewModelScope.launch { settingsRepository.setSelectedAmbientAudio(path) }
    }

    // ── 音频可视化 ──────────────────────────────────────

    val audioVisualizerEnabled: StateFlow<Boolean> = settingsRepository.getAudioVisualizerEnabled()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setAudioVisualizer(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAudioVisualizerEnabled(enabled) }
    }

    // ── 音量触发特效 ────────────────────────────────────

    val volumeTriggerEnabled: StateFlow<Boolean> = settingsRepository.getVolumeTriggerEnabled()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val volumeTriggerThreshold: StateFlow<Int> = settingsRepository.getVolumeTriggerThreshold()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 70)

    val hapticTriggerThreshold: StateFlow<Int> = settingsRepository.getHapticTriggerThreshold()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 40)

    val volumeTriggerEffect: StateFlow<Int> = settingsRepository.getVolumeTriggerEffect()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setVolumeTriggerEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setVolumeTriggerEnabled(enabled) }
    }

    fun setVolumeTriggerThreshold(threshold: Int) {
        viewModelScope.launch { settingsRepository.setVolumeTriggerThreshold(threshold) }
    }

    fun setHapticTriggerThreshold(threshold: Int) {
        viewModelScope.launch { settingsRepository.setHapticTriggerThreshold(threshold) }
    }

    fun setVolumeTriggerEffect(effect: Int) {
        viewModelScope.launch { settingsRepository.setVolumeTriggerEffect(effect) }
    }

    val volumeTriggerColor: StateFlow<Long> = settingsRepository.getVolumeTriggerColor()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0xFFFFFFFF)
    fun setVolumeTriggerColor(color: Long) {
        viewModelScope.launch { settingsRepository.setVolumeTriggerColor(color) }
    }

    val volumeTriggerEmoji: StateFlow<String> = settingsRepository.getVolumeTriggerEmoji()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    fun setVolumeTriggerEmoji(emoji: String) {
        viewModelScope.launch { settingsRepository.setVolumeTriggerEmoji(emoji) }
    }

    val volumeTriggerAnimType: StateFlow<Int> = settingsRepository.getVolumeTriggerAnimType()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    fun setVolumeTriggerAnimType(type: Int) {
        viewModelScope.launch { settingsRepository.setVolumeTriggerAnimType(type) }
    }

    // ── 催眠模式 ──────────────────────────────────────────

    val hypnosisModeEnabled: StateFlow<Boolean> = settingsRepository.getHypnosisModeEnabled()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hypnosisBgType: StateFlow<Int> = settingsRepository.getHypnosisBackgroundType()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setHypnosisModeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHypnosisModeEnabled(enabled) }
    }

    fun setHypnosisBgType(type: Int) {
        viewModelScope.launch { settingsRepository.setHypnosisBackgroundType(type) }
    }

    // ── 播放界面特效 ───────────────────────────────────

    val playEffectsEnabled: StateFlow<Boolean> = settingsRepository.getPlayEffectsEnabledFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun setPlayEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setPlayEffectsEnabled(enabled) }
    }

    // ── 通知与锁屏 ──────────────────────────────────────

    val showNotification: StateFlow<Boolean> = settingsRepository.getShowNotification()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val showOnLockScreen: StateFlow<Boolean> = settingsRepository.getShowOnLockScreen()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setShowNotification(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowNotification(enabled) }
    }

    fun setShowOnLockScreen(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowOnLockScreen(enabled) }
    }

    // ── 触发特效参数 ────────────────────────────────────

    val triggerParticleCount: StateFlow<Int> = settingsRepository.getTriggerParticleCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 16)

    val triggerCooldownMs: StateFlow<Int> = settingsRepository.getTriggerCooldownMs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1000)

    fun setTriggerParticleCount(count: Int) {
        viewModelScope.launch { settingsRepository.setTriggerParticleCount(count) }
    }

    fun setTriggerCooldownMs(cooldownMs: Int) {
        viewModelScope.launch { settingsRepository.setTriggerCooldownMs(cooldownMs) }
    }

    // ── 环境音渐入渐出 ──────────────────────────────────

    private val _ambientFadeMs = MutableStateFlow(PlaybackFade.ambientMs(prefs.getInt("ambient_fade_ms", 800)))
    val ambientFadeMs = _ambientFadeMs.asStateFlow()

    fun setAmbientFadeMs(ms: Int) {
        _ambientFadeMs.value = PlaybackFade.ambientMs(ms)
        prefs.edit().putInt("ambient_fade_ms", _ambientFadeMs.value).apply()
    }

    // Read the legacy shared fade duration until the pause setting is changed.
    private val _pauseFadeMs = MutableStateFlow(prefs.getInt("pause_fade_ms", prefs.getInt("volume_fade_ms", 0)))
    val pauseFadeMs = _pauseFadeMs.asStateFlow()

    fun setPauseFadeMs(ms: Int) {
        _pauseFadeMs.value = ms.coerceIn(0, 3000)
        prefs.edit().putInt("pause_fade_ms", _pauseFadeMs.value).apply()
    }

    val ambientFadeEnabled: StateFlow<Boolean> = settingsRepository.getAmbientFadeEnabled()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setAmbientFadeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAmbientFadeEnabled(enabled) }
    }

    // ── 淡出模式 ────────────────────────────────────────

    val fadeOutMode: StateFlow<Int> = settingsRepository.getFadeOutMode()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setFadeOutMode(mode: Int) {
        viewModelScope.launch { settingsRepository.setFadeOutMode(mode) }
    }

    // ── 记忆播放 ────────────────────────────────────────

    val rememberPlayback: StateFlow<Boolean> = settingsRepository.getRememberPlayback()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun setRememberPlayback(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setRememberPlayback(enabled) }
    }

    // ── 个人偏好：自动播放 / 结束进程 ───────────────────

    val autoPlayEnabled: StateFlow<Boolean> = settingsRepository.getAutoPlayEnabled()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val killOnTaskRemoved: StateFlow<Boolean> = settingsRepository.getKillOnTaskRemoved()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val hideStatusBar: StateFlow<Boolean> = settingsRepository.getHideStatusBar()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setAutoPlayEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoPlayEnabled(enabled) }
    }
    fun setKillOnTaskRemoved(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setKillOnTaskRemoved(enabled) }
    }
    fun setHideStatusBar(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHideStatusBar(enabled) }
    }

    // ── 无障碍：显示大小缩放 ───────────────────────────

    val displayScale: StateFlow<Float> = settingsRepository.getDisplayScale()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1f)

    fun setDisplayScale(scale: Float) {
        viewModelScope.launch { settingsRepository.setDisplayScale(scale) }
    }

    // ── 外观与主题：背景图模糊化 ───────────────────────

    val blurBackgroundImage: StateFlow<Boolean> = settingsRepository.getBlurBackgroundImage()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setBlurBackgroundImage(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBlurBackgroundImage(enabled) }
    }

    // ── 外观与主题：透明磨砂质感 ───────────────────────

    val frostedGlassEnabled: StateFlow<Boolean> = settingsRepository.getFrostedGlassEnabled()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setFrostedGlassEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setFrostedGlassEnabled(enabled) }
    }

    // ── 播放设置 ──────────────────────────────────────

    val bluetoothStopEnabled: StateFlow<Boolean> = settingsRepository.getBluetoothStopEnabled()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val bluetoothResumeEnabled: StateFlow<Boolean> = settingsRepository.getBluetoothResumeEnabled()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val pauseOnOtherAudio: StateFlow<Boolean> = settingsRepository.getPauseOnOtherAudio()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val seekTimeSeconds: StateFlow<Int> = settingsRepository.getSeekTimeSeconds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 15)
    val volumeFadeMs: StateFlow<Int> = settingsRepository.getVolumeFadeMs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setBluetoothStopEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBluetoothStopEnabled(enabled) }
    }
    fun setBluetoothResumeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBluetoothResumeEnabled(enabled) }
    }
    fun setPauseOnOtherAudio(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setPauseOnOtherAudio(enabled) }
    }
    fun setSeekTimeSeconds(seconds: Int) {
        viewModelScope.launch { settingsRepository.setSeekTimeSeconds(seconds) }
    }
    fun setVolumeFadeMs(ms: Int) {
        if (!prefs.contains("pause_fade_ms")) setPauseFadeMs(pauseFadeMs.value)
        viewModelScope.launch { settingsRepository.setVolumeFadeMs(ms) }
    }

    // ── 歌词设置 ──────────────────────────────────────
    // 字体大小/行间距按播放页风格区分：0 = 沉浸模式，1 = 正常模式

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
    val lyricsDisplayArea: StateFlow<Int> = settingsRepository.getLyricsDisplayArea()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val lyricsAlignment: StateFlow<Int> = settingsRepository.getLyricsAlignment()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val lyricsMode: StateFlow<Int> = settingsRepository.getLyricsMode()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val lyricsScrollStyle: StateFlow<Int> = settingsRepository.getLyricsScrollStyle()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val appFontPath: StateFlow<String?> = settingsRepository.getAppFontPath()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setLyricsFontSize(mode: Int, sp: Int) {
        viewModelScope.launch { settingsRepository.setLyricsFontSize(mode, sp) }
    }
    fun setLyricsShadowEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setLyricsShadowEnabled(enabled) }
    }
    fun setLyricsLineSpacing(mode: Int, spacing: Float) {
        viewModelScope.launch { settingsRepository.setLyricsLineSpacing(mode, spacing) }
    }
    fun setLyricsDisplayArea(area: Int) {
        viewModelScope.launch { settingsRepository.setLyricsDisplayArea(area) }
    }
    fun setLyricsAlignment(alignment: Int) {
        viewModelScope.launch { settingsRepository.setLyricsAlignment(alignment) }
    }
    fun setLyricsMode(mode: Int) {
        viewModelScope.launch { settingsRepository.setLyricsMode(mode) }
    }
    fun setLyricsScrollStyle(style: Int) {
        viewModelScope.launch { settingsRepository.setLyricsScrollStyle(style) }
    }
    fun setAppFontPath(path: String?) {
        viewModelScope.launch { settingsRepository.setAppFontPath(path) }
    }

    // ── 音量阈值 ──────────────────────────────────────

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

    // ── 音源管理 ──────────────────────────────────────────

    val musicSources: StateFlow<List<SourceConfig>> = musicSourceManager.sources
    val activeSourceId: StateFlow<String> = musicSourceManager.activeSourceId

    fun setActiveSource(id: String) {
        viewModelScope.launch { musicSourceManager.setActive(id) }
    }

    // ── 个人账号管理 ──────────────────────────────────────────

    data class AccountInfo(
        val config: SourceConfig,
        val nickname: String,
        val loginTime: Long
    )

    private val _accounts = MutableStateFlow<List<AccountInfo>>(emptyList())
    val accounts: StateFlow<List<AccountInfo>> = _accounts.asStateFlow()

    /** 重新读取各平台的登录信息（登录/退出后调用），并对已登录但昵称为空的平台按需拉取昵称。 */
    fun refreshAccounts() {
        _connectionStatus.value = emptyMap()
        _accounts.value = musicSources.value.map { config ->
            val login = settingsRepository.getMusicLogin(config.id)
            AccountInfo(config, login.nickname, login.loginTime)
        }
        resolveMissingNicknames()
        if (musicSourceManager.sourceForId("netease")?.isLoggedIn?.value == true) {
            checkConnection("netease")
        }
    }

    /** 网页/扫码登录时 nickname 为空：对已登录平台异步拉取真实昵称（或 QQ 号）补全显示。 */
    private fun resolveMissingNicknames() {
        viewModelScope.launch {
            _accounts.value.forEach { account ->
                if (account.nickname.isBlank() && account.config.id != "netease") {
                    val source = musicSourceManager.sourceFor(account.config)
                    if (source.isLoggedIn.value) {
                        val nickname = runCatching { source.resolveAccountNickname() }.getOrDefault("")
                        if (nickname.isNotBlank()) {
                            _accounts.value = _accounts.value.map {
                                if (it.config.id == account.config.id) it.copy(nickname = nickname) else it
                            }
                        }
                    }
                }
            }
        }
    }

    fun musicSourceFor(config: SourceConfig): MusicSource = musicSourceManager.sourceFor(config)

    /** 连接状态：null=检查中，true=正常，false=异常。 */
    private val _connectionStatus = MutableStateFlow<Map<String, Boolean?>>(emptyMap())
    val connectionStatus: StateFlow<Map<String, Boolean?>> = _connectionStatus.asStateFlow()

    /** 网易云使用账号资料验证，公开推荐即使未登录也可访问。 */
    fun checkConnection(sourceId: String) {
        viewModelScope.launch {
            _connectionStatus.value = _connectionStatus.value + (sourceId to null)
            val source = musicSourceManager.sourceForId(sourceId)
            val ok = source != null && source.isLoggedIn.value &&
                runCatching { source.checkConnection() }.getOrDefault(false)
            val login = settingsRepository.getMusicLogin(sourceId)
            _accounts.value = _accounts.value.map {
                if (it.config.id == sourceId) it.copy(nickname = login.nickname, loginTime = login.loginTime) else it
            }
            _connectionStatus.value = _connectionStatus.value + (sourceId to ok)
        }
    }

    // ── 遮罩工具 ──────────────────────────────────────────

    companion object {
        val volumeEffectOptions = listOf(
            R.string.settings_trigger_anim_diffuse,
            R.string.settings_trigger_anim_flicker,
            R.string.settings_trigger_anim_fountain
        )

        val triggerColorOptions = listOf(
            0xFFFFFFFFL,
            0xFFBB86FCL,
            0xFFFFD740L,
            0xFF03DAC6L,
            0xFFFF4081L,
            0xFF69F0AEL
        )

        /** 纯色/多色背景选项：单色为 1 个颜色，双色/三色为渐变。 */
        data class BgColorOption(val labelRes: Int, val colors: List<Color>) {
            val brush: Brush
                get() = if (colors.size == 1) SolidColor(colors[0]) else Brush.verticalGradient(colors)
        }

        val bgColorOptions = listOf(
            // 深色单色
            BgColorOption(R.string.settings_bg_deep_black, listOf(Color(0xFF0D0D0D))),
            BgColorOption(R.string.settings_bg_deep_blue, listOf(Color(0xFF1A1A2E))),
            BgColorOption(R.string.settings_bg_dark_purple, listOf(Color(0xFF1A0A2E))),
            BgColorOption(R.string.settings_bg_dark_green, listOf(Color(0xFF0A1A1A))),
            // 浅色单色
            BgColorOption(R.string.settings_bg_light_gray, listOf(Color(0xFFF5F5F7))),
            BgColorOption(R.string.settings_bg_light_blue, listOf(Color(0xFFE3F2FD))),
            BgColorOption(R.string.settings_bg_light_pink, listOf(Color(0xFFFCE4EC))),
            BgColorOption(R.string.settings_bg_light_mint, listOf(Color(0xFFE8F5E9))),
            // 双色调
            BgColorOption(R.string.settings_bg_duo_dusk, listOf(Color(0xFF2C3E50), Color(0xFF4CA1AF))),
            BgColorOption(R.string.settings_bg_duo_sunset, listOf(Color(0xFFFF7E5F), Color(0xFFFEB47B))),
            BgColorOption(R.string.settings_bg_duo_lilac, listOf(Color(0xFF7F7FD5), Color(0xFF86A8E7))),
            // 三色调
            BgColorOption(R.string.settings_bg_tri_aurora, listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))),
            BgColorOption(R.string.settings_bg_tri_candy, listOf(Color(0xFFFF9A9E), Color(0xFFFAD0C4), Color(0xFFFBC2EB)))
        )

        /** 隐私遮罩：保留首尾字符，中间替换为星号 */
        fun maskTitle(title: String): String {
            if (title.length <= 2) return title
            val first = title.first()
            val last = title.last()
            val stars = "*".repeat(title.length - 2)
            return "$first$stars$last"
        }
    }
}

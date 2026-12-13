package com.asmrhelper.domain.repository

import com.asmrhelper.domain.model.BackgroundImage
import com.asmrhelper.domain.model.music.MusicLogin
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun getBackgroundImages(): Flow<List<BackgroundImage>>
    suspend fun addBackgroundImage(name: String, filePath: String): Long
    suspend fun deleteBackgroundImage(id: Long)
    suspend fun bindAudioToImage(audioId: Long, imageId: Long)
    suspend fun unbindAudioFromImage(audioId: Long, imageId: Long)
    suspend fun getBindingForAudio(audioId: Long): BackgroundImage?
    fun isPrivacyMode(): Flow<Boolean>
    suspend fun setPrivacyMode(enabled: Boolean)
    fun getThemePresetOrdinal(): Flow<Int>
    suspend fun setThemePresetOrdinal(ordinal: Int)
    // 主题模式：0 = 跟随系统（默认），1 = 浅色，2 = 深色
    fun getThemeMode(): Flow<Int>
    suspend fun setThemeMode(mode: Int)
    // 播放模式：0 = ASMR（默认），1 = MUSIC
    fun getPlaybackMode(): Flow<Int>
    suspend fun setPlaybackMode(mode: Int)
    // 播放页风格：0 = 沉浸（默认），1 = 正常
    fun getMusicPlayStyle(): Flow<Int>
    suspend fun setMusicPlayStyle(style: Int)
    // 应用语言：0 = 跟随系统（默认），1 = 中文，2 = 英文
    fun getAppLanguage(): Flow<Int>
    suspend fun setAppLanguage(mode: Int)
    fun getBgColorIndex(): Flow<Int>
    suspend fun setBgColorIndex(index: Int)
    fun observeBindingPath(audioId: Long): Flow<String?>
    fun getCurrentBgImagePath(): Flow<String?>
    suspend fun setCurrentBgImagePath(path: String?)
    fun getAmbientAudios(): Flow<List<String>>
    suspend fun addAmbientAudio(path: String)
    suspend fun removeAmbientAudio(path: String)
    suspend fun getSelectedAmbientAudio(): String?
    suspend fun setSelectedAmbientAudio(path: String?)
    fun getBuiltInResId(path: String): Int
    fun getBuiltInAmbients(): List<String>
    fun getAudioVisualizerEnabled(): Flow<Boolean>
    suspend fun setAudioVisualizerEnabled(enabled: Boolean)
    fun getVolumeTriggerEnabled(): Flow<Boolean>
    suspend fun setVolumeTriggerEnabled(enabled: Boolean)
    fun getVolumeTriggerThreshold(): Flow<Int>
    suspend fun setVolumeTriggerThreshold(threshold: Int)
    fun getHapticTriggerThreshold(): Flow<Int>
    suspend fun setHapticTriggerThreshold(threshold: Int)
    fun getVolumeTriggerEffect(): Flow<Int> // now used as animation type (0=spray, 1=flash, 2=fountain)
    suspend fun setVolumeTriggerEffect(effect: Int)
    fun getVolumeTriggerColor(): Flow<Long>
    suspend fun setVolumeTriggerColor(color: Long)
    fun getVolumeTriggerEmoji(): Flow<String>
    suspend fun setVolumeTriggerEmoji(emoji: String)
    fun getVolumeTriggerAnimType(): Flow<Int>
    suspend fun setVolumeTriggerAnimType(type: Int)
    fun getHypnosisModeEnabled(): Flow<Boolean>
    suspend fun setHypnosisModeEnabled(enabled: Boolean)
    fun getHypnosisBackgroundType(): Flow<Int>
    suspend fun setHypnosisBackgroundType(type: Int)

    // ── 通知与锁屏 ───────────────────────────────────
    fun getShowNotification(): Flow<Boolean>
    suspend fun setShowNotification(enabled: Boolean)
    fun getShowOnLockScreen(): Flow<Boolean>
    suspend fun setShowOnLockScreen(enabled: Boolean)

    // ── 触发特效参数 ─────────────────────────────────
    fun getTriggerParticleCount(): Flow<Int>
    suspend fun setTriggerParticleCount(count: Int)
    fun getTriggerCooldownMs(): Flow<Int>
    suspend fun setTriggerCooldownMs(cooldownMs: Int)

    // ── 播放界面特效 ─────────────────────────────────
    fun getPlayEffectsEnabled(): Boolean
    fun getPlayEffectsEnabledFlow(): Flow<Boolean>
    suspend fun setPlayEffectsEnabled(enabled: Boolean)

    // ── 环境音渐入渐出 ─────────────────────────────────
    fun getAmbientFadeEnabled(): Flow<Boolean>
    suspend fun setAmbientFadeEnabled(enabled: Boolean)

    // ── 淡出模式 ───────────────────────────────────────
    // 0 = 在当前位置淡出; 1 = 在歌曲/音频结尾时淡出
    fun getFadeOutMode(): Flow<Int>
    suspend fun setFadeOutMode(mode: Int)

    // ── 记忆播放 ───────────────────────────────────────
    fun getRememberPlayback(): Flow<Boolean>
    suspend fun setRememberPlayback(enabled: Boolean)

    // ── 播放设置 ───────────────────────────────────────
    // 断开蓝牙/耳机时停止播放
    fun getBluetoothStopEnabled(): Flow<Boolean>
    suspend fun setBluetoothStopEnabled(enabled: Boolean)
    // 连接耳机时自动续播
    fun getBluetoothResumeEnabled(): Flow<Boolean>
    suspend fun setBluetoothResumeEnabled(enabled: Boolean)
    // 其他应用播放音频时暂停
    fun getPauseOnOtherAudio(): Flow<Boolean>
    suspend fun setPauseOnOtherAudio(enabled: Boolean)
    // 快进/快退时间（秒，5~30）
    fun getSeekTimeSeconds(): Flow<Int>
    suspend fun setSeekTimeSeconds(seconds: Int)
    // 播放时渐强/暂停时渐弱音量的时长（ms，0=关闭）
    fun getVolumeFadeMs(): Flow<Int>
    suspend fun setVolumeFadeMs(ms: Int)

    // ── 歌词设置 ───────────────────────────────────────
    // 字体大小/行间距按播放页风格区分：0 = 沉浸模式，1 = 正常模式
    fun getLyricsFontSize(mode: Int): Flow<Int>
    suspend fun setLyricsFontSize(mode: Int, sp: Int)
    fun getLyricsShadowEnabled(): Flow<Boolean>
    suspend fun setLyricsShadowEnabled(enabled: Boolean)
    fun getLyricsLineSpacing(mode: Int): Flow<Float>
    suspend fun setLyricsLineSpacing(mode: Int, spacing: Float)
    fun getLyricsDisplayArea(): Flow<Int> // 0=上三分之一, 1=全屏
    suspend fun setLyricsDisplayArea(area: Int)
    fun getLyricsAlignment(): Flow<Int> // 0=居中, 1=左对齐, 2=右对齐
    suspend fun setLyricsAlignment(alignment: Int)
    fun getLyricsMode(): Flow<Int> // 0=跳转(逐词蹦出), 1=滑动(带上下文)
    suspend fun setLyricsMode(mode: Int)
    fun getLyricsScrollStyle(): Flow<Int> // 滑动歌词样式：0=平铺（默认），1=鱼眼
    suspend fun setLyricsScrollStyle(style: Int)
    // 歌词副文本（翻译/谐音）显示模式：0=关闭（默认），1=翻译，2=谐音
    fun getLyricCaptionMode(): Flow<Int>
    suspend fun setLyricCaptionMode(mode: Int)
    fun getAppFontPath(): Flow<String?> // 自定义字体文件路径，null=跟随系统
    suspend fun setAppFontPath(path: String?)

    // ── 音量阈值 ───────────────────────────────────────
    // 0=响度模式(目标响度), 1=阈值模式(最小/最大阈值压缩)
    fun getVolumeThresholdMode(): Flow<Int>
    suspend fun setVolumeThresholdMode(mode: Int)
    fun getMinThresholdDb(): Flow<Int> // 最小阈值 dB (-60~0)
    suspend fun setMinThresholdDb(db: Int)
    fun getMaxThresholdDb(): Flow<Int> // 最大阈值 dB (-40~0)
    suspend fun setMaxThresholdDb(db: Int)

    // ── 音乐音源 ───────────────────────────────────────
    fun getActiveSourceId(): Flow<String> // 默认 "netease"
    suspend fun setActiveSourceId(id: String)

    // ── 音乐平台登录态（cookie + 昵称，键 music_login_<id>）──
    fun getMusicLogin(sourceId: String): MusicLogin
    fun setMusicLogin(sourceId: String, login: MusicLogin)
    suspend fun clearMusicLogin(sourceId: String)

    // ── 播放页背景 / 音质 / 歌词偏移 ─────────────────────
    // 背景模式：PlaybackBackgroundMode.name（默认 BLURRED_COVER）
    fun getPlaybackBackgroundMode(): Flow<String>
    suspend fun setPlaybackBackgroundMode(mode: String)
    // 反差模式：用主题色反色替代「主题色+专辑色」混合（默认关闭）
    fun getBackgroundContrastMode(): Flow<Boolean>
    suspend fun setBackgroundContrastMode(enabled: Boolean)
    // 音质档位：PlaybackQuality.key（默认 excellent）
    fun getPlaybackQuality(): Flow<String>
    suspend fun setPlaybackQuality(quality: String)
    // 歌词时间轴偏移（±2000ms，默认 0）
    fun getLyricOffsetMs(): Flow<Int>
    suspend fun setLyricOffsetMs(offsetMs: Int)

    // ── 发现页模块显示开关 ───────────────────────────────
    // 隐藏的模块 id 集合（DiscoverModule.*），默认空 = 全显示
    fun getDiscoverHiddenModules(): Flow<Set<String>>
    suspend fun setDiscoverModuleHidden(module: String, hidden: Boolean)

    // ── 外观与主题：背景图模糊化 ───────────────────────────
    // 上传/选用的背景图片是否模糊化处理（默认关闭）
    fun getBlurBackgroundImage(): Flow<Boolean>
    suspend fun setBlurBackgroundImage(enabled: Boolean)

    // ── 外观与主题：透明磨砂质感 ───────────────────────────
    // 开启后菜单/对话框改用半透明磨砂玻璃面（默认关闭）
    fun getFrostedGlassEnabled(): Flow<Boolean>
    suspend fun setFrostedGlassEnabled(enabled: Boolean)

    // ── 个人偏好：自动播放 ────────────────────────────────
    // 打开软件后自动续播上次的歌曲（默认关闭）
    fun getAutoPlayEnabled(): Flow<Boolean>
    suspend fun setAutoPlayEnabled(enabled: Boolean)

    // ── 个人偏好：从最近任务清除时结束进程 ─────────────────
    // 开启后从最近任务划掉 NACRE 时主动结束进程（默认关闭）
    fun getKillOnTaskRemoved(): Flow<Boolean>
    suspend fun setKillOnTaskRemoved(enabled: Boolean)

    // ── 无障碍：显示大小缩放 ──────────────────────────────
    // UI 整体缩放系数（1.0 = 100%，默认 1.0）
    fun getDisplayScale(): Flow<Float>
    suspend fun setDisplayScale(scale: Float)

    // ── 个人偏好：隐藏状态栏 ──────────────────────────────
    fun getHideStatusBar(): Flow<Boolean>
    suspend fun setHideStatusBar(enabled: Boolean)
}

package com.asmrhelper.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.asmrhelper.data.local.db.dao.BackgroundImageDao
import com.asmrhelper.data.local.db.entity.AudioBgBinding
import com.asmrhelper.data.local.db.entity.BackgroundImageEntity
import com.asmrhelper.data.mapper.toDomain
import com.asmrhelper.data.mapper.toEntity
import com.asmrhelper.domain.model.BackgroundImage
import com.asmrhelper.domain.model.music.MusicLogin
import com.asmrhelper.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONArray
import com.asmrhelper.R
import com.asmrhelper.ui.theme.migrateDarkThemeToThemeMode

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val imageDao: BackgroundImageDao,
    @ApplicationContext private val context: Context
) : SettingsRepository {

    private val prefs = context.getSharedPreferences("asmr_settings", Context.MODE_PRIVATE)
    private val _privacyMode = MutableStateFlow(prefs.getBoolean("privacy_mode", false))
    private val _themePresetOrdinal = MutableStateFlow(migrateThemePreset(prefs))
    private val _themeMode = MutableStateFlow(
        migrateDarkThemeToThemeMode(
            if (prefs.contains("dark_theme")) prefs.getBoolean("dark_theme", true) else null
        ).ordinal
    )
    private val _bgColorIndex = MutableStateFlow(prefs.getInt("bg_color_index", 0))
    private val _visualizerEnabled = MutableStateFlow(prefs.getBoolean("audio_visualizer", false))
    private val _triggerEnabled = MutableStateFlow(prefs.getBoolean("volume_trigger", false))
    private val _triggerThreshold = MutableStateFlow(prefs.getInt("volume_threshold", 70))
    private val _hapticTriggerThreshold = MutableStateFlow(prefs.getInt("haptic_trigger_threshold", 40))
    private val _triggerEffect = MutableStateFlow(prefs.getInt("volume_effect", 0))
    private val _ambientAudios = MutableStateFlow(loadAmbientList())
    private val _hypnosisEnabled = MutableStateFlow(prefs.getBoolean("hypnosis_mode", false))
    private val _hypnosisBgType = MutableStateFlow(prefs.getInt("hypnosis_bg_type", 0))
    private val _activeSourceId = MutableStateFlow(prefs.getString("music_active_source", "netease") ?: "netease")

    override fun getBackgroundImages(): Flow<List<BackgroundImage>> =
        imageDao.getAllImages().map { list -> list.map { it.toDomain() } }

    override suspend fun addBackgroundImage(name: String, filePath: String): Long =
        imageDao.insertImage(BackgroundImageEntity(name = name, filePath = filePath))

    override suspend fun deleteBackgroundImage(id: Long) =
        imageDao.deleteImage(id)

    override suspend fun bindAudioToImage(audioId: Long, imageId: Long) =
        imageDao.bindAudioToImage(AudioBgBinding(audioId, imageId))

    override suspend fun unbindAudioFromImage(audioId: Long, imageId: Long) =
        imageDao.unbindAudioFromImage(audioId, imageId)

    override suspend fun getBindingForAudio(audioId: Long): BackgroundImage? =
        imageDao.getBindingForAudio(audioId)?.toDomain()

    override fun isPrivacyMode(): Flow<Boolean> = _privacyMode

    override suspend fun setPrivacyMode(enabled: Boolean) {
        prefs.edit().putBoolean("privacy_mode", enabled).apply()
        _privacyMode.value = enabled
    }

    /**
     * 一次性迁移：v1 强调色预设序号里没有「苹果蓝」，本次在最前插入后，
     * 已保存的旧序号会整体错位一位（暖橙→暗夜紫等）。这里把 >=1 的旧序号 +1，
     * 旧默认 0（暗夜紫）保持 0，即新默认「苹果蓝」。用标志位保证只迁移一次。
     */
    private fun migrateThemePreset(prefs: SharedPreferences): Int {
        if (prefs.getBoolean("theme_preset_migrated", false)) {
            return prefs.getInt("theme_preset", 0)
        }
        val old = prefs.getInt("theme_preset", 0)
        val migrated = if (old >= 1) old + 1 else old
        prefs.edit()
            .putInt("theme_preset", migrated)
            .putBoolean("theme_preset_migrated", true)
            .apply()
        return migrated
    }

    override fun getThemePresetOrdinal(): Flow<Int> = _themePresetOrdinal

    override suspend fun setThemePresetOrdinal(ordinal: Int) {
        prefs.edit().putInt("theme_preset", ordinal).apply()
        _themePresetOrdinal.value = ordinal
    }

    override fun getThemeMode(): Flow<Int> = _themeMode

    override suspend fun setThemeMode(mode: Int) {
        prefs.edit().putInt("theme_mode", mode).apply()
        _themeMode.value = mode
    }

    // ── 播放模式 ───────────────────────────────────────

    private val _playbackMode = MutableStateFlow(prefs.getInt("playback_mode", 0))
    override fun getPlaybackMode(): Flow<Int> = _playbackMode
    override suspend fun setPlaybackMode(mode: Int) {
        prefs.edit().putInt("playback_mode", mode).apply()
        _playbackMode.value = mode
    }

    // ── 播放页风格（沉浸 / 正常）────────────────────────

    private val _musicPlayStyle = MutableStateFlow(prefs.getInt("music_play_style", 0))
    override fun getMusicPlayStyle(): Flow<Int> = _musicPlayStyle
    override suspend fun setMusicPlayStyle(style: Int) {
        prefs.edit().putInt("music_play_style", style).apply()
        _musicPlayStyle.value = style
    }

    // ── 应用语言 ───────────────────────────────────────

    private val _appLanguage = MutableStateFlow(prefs.getInt("app_language", 0))
    override fun getAppLanguage(): Flow<Int> = _appLanguage
    override suspend fun setAppLanguage(mode: Int) {
        prefs.edit().putInt("app_language", mode).apply()
        _appLanguage.value = mode
    }

    override fun getBgColorIndex(): Flow<Int> = _bgColorIndex

    override suspend fun setBgColorIndex(index: Int) {
        prefs.edit().putInt("bg_color_index", index).apply()
        _bgColorIndex.value = index
    }

    private val _currentBgImagePath = MutableStateFlow(prefs.getString("current_bg_image", null))
    override fun observeBindingPath(audioId: Long): Flow<String?> = imageDao.observeBindingPath(audioId)
    override fun getCurrentBgImagePath(): Flow<String?> = _currentBgImagePath
    override suspend fun setCurrentBgImagePath(path: String?) {
        if (path != null) prefs.edit().putString("current_bg_image", path).apply()
        else prefs.edit().remove("current_bg_image").apply()
        _currentBgImagePath.value = path
    }

    // ── Ambient audios ─────────────────────────────────

    /** Built-in ambient sound OGG files in res/raw/.
     *  Key = the "builtin:" path used by AmbientSource, value = R.raw resource ID. */
    private val builtInAmbientResIds = mapOf(
        "builtin:ambient_rain" to R.raw.ambient_rain,
        "builtin:ambient_stream" to R.raw.ambient_stream,
        "builtin:ambient_campfire" to R.raw.ambient_campfire,
        "builtin:ambient_wind" to R.raw.ambient_wind,
        "builtin:ambient_thunder" to R.raw.ambient_thunder,
        "builtin:ambient_ocean" to R.raw.ambient_ocean,
    )

    /** Returns the res/raw ID for a built-in ambient, or 0 if not found. */
    override fun getBuiltInResId(path: String): Int = builtInAmbientResIds[path] ?: 0

    /** All built-in ambient paths, always available. */
    override fun getBuiltInAmbients(): List<String> = builtInAmbientResIds.keys.toList()

    override fun getAmbientAudios(): Flow<List<String>> = _ambientAudios

    override suspend fun addAmbientAudio(path: String) {
        val list = _ambientAudios.value.toMutableList()
        if (path !in list) {
            list.add(path)
            saveAmbientList(list)
            _ambientAudios.value = list
        }
    }

    override suspend fun removeAmbientAudio(path: String) {
        val list = _ambientAudios.value.toMutableList()
        list.remove(path)
        saveAmbientList(list)
        _ambientAudios.value = list
        if (getSelectedAmbientAudio() == path) setSelectedAmbientAudio(null)
    }

    override suspend fun getSelectedAmbientAudio(): String? =
        prefs.getString("selected_ambient", null)

    override suspend fun setSelectedAmbientAudio(path: String?) {
        if (path != null) prefs.edit().putString("selected_ambient", path).apply()
        else prefs.edit().remove("selected_ambient").apply()
    }

    // ── Audio visualizer ───────────────────────────────

    override fun getAudioVisualizerEnabled(): Flow<Boolean> = _visualizerEnabled

    override suspend fun setAudioVisualizerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("audio_visualizer", enabled).apply()
        _visualizerEnabled.value = enabled
    }

    // ── Volume trigger ─────────────────────────────────

    override fun getVolumeTriggerEnabled(): Flow<Boolean> = _triggerEnabled

    override suspend fun setVolumeTriggerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("volume_trigger", enabled).apply()
        _triggerEnabled.value = enabled
    }

    override fun getVolumeTriggerThreshold(): Flow<Int> = _triggerThreshold

    override suspend fun setVolumeTriggerThreshold(threshold: Int) {
        prefs.edit().putInt("volume_threshold", threshold).apply()
        _triggerThreshold.value = threshold
    }

    override fun getHapticTriggerThreshold(): Flow<Int> = _hapticTriggerThreshold

    override suspend fun setHapticTriggerThreshold(threshold: Int) {
        prefs.edit().putInt("haptic_trigger_threshold", threshold.coerceIn(0, 100)).apply()
        _hapticTriggerThreshold.value = threshold.coerceIn(0, 100)
    }

    override fun getVolumeTriggerEffect(): Flow<Int> = _triggerEffect

    override suspend fun setVolumeTriggerEffect(effect: Int) {
        prefs.edit().putInt("volume_effect", effect).apply()
        _triggerEffect.value = effect
    }

    private val _triggerColor = MutableStateFlow(prefs.getLong("volume_effect_color", 0xFFFFFFFF))
    override fun getVolumeTriggerColor(): Flow<Long> = _triggerColor
    override suspend fun setVolumeTriggerColor(color: Long) {
        prefs.edit().putLong("volume_effect_color", color).apply()
        _triggerColor.value = color
    }

    private val _triggerEmoji = MutableStateFlow(prefs.getString("volume_effect_emoji", "") ?: "")
    override fun getVolumeTriggerEmoji(): Flow<String> = _triggerEmoji
    override suspend fun setVolumeTriggerEmoji(emoji: String) {
        prefs.edit().putString("volume_effect_emoji", emoji).apply()
        _triggerEmoji.value = emoji
    }

    private val _triggerAnimType = MutableStateFlow(prefs.getInt("volume_effect_anim", 0))
    override fun getVolumeTriggerAnimType(): Flow<Int> = _triggerAnimType
    override suspend fun setVolumeTriggerAnimType(type: Int) {
        prefs.edit().putInt("volume_effect_anim", type).apply()
        _triggerAnimType.value = type
    }

    // ── Hypnosis mode ────────────────────────────────

    override fun getHypnosisModeEnabled(): Flow<Boolean> = _hypnosisEnabled

    override suspend fun setHypnosisModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("hypnosis_mode", enabled).apply()
        _hypnosisEnabled.value = enabled
    }

    override fun getHypnosisBackgroundType(): Flow<Int> = _hypnosisBgType

    override suspend fun setHypnosisBackgroundType(type: Int) {
        prefs.edit().putInt("hypnosis_bg_type", type).apply()
        _hypnosisBgType.value = type
    }

    // ── 通知与锁屏 ───────────────────────────────────

    private val _showNotification = MutableStateFlow(prefs.getBoolean("show_notification", true))
    override fun getShowNotification(): Flow<Boolean> = _showNotification
    override suspend fun setShowNotification(enabled: Boolean) {
        prefs.edit().putBoolean("show_notification", enabled).apply()
        _showNotification.value = enabled
    }

    private val _showOnLockScreen = MutableStateFlow(prefs.getBoolean("show_on_lockscreen", false))
    override fun getShowOnLockScreen(): Flow<Boolean> = _showOnLockScreen
    override suspend fun setShowOnLockScreen(enabled: Boolean) {
        prefs.edit().putBoolean("show_on_lockscreen", enabled).apply()
        _showOnLockScreen.value = enabled
    }

    // ── 触发特效参数 ─────────────────────────────────

    private val _triggerParticleCount = MutableStateFlow(prefs.getInt("trigger_particle_count", 16))
    override fun getTriggerParticleCount(): Flow<Int> = _triggerParticleCount
    override suspend fun setTriggerParticleCount(count: Int) {
        prefs.edit().putInt("trigger_particle_count", count).apply()
        _triggerParticleCount.value = count
    }

    private val _triggerCooldownMs = MutableStateFlow(prefs.getInt("trigger_cooldown_ms", 1000))
    override fun getTriggerCooldownMs(): Flow<Int> = _triggerCooldownMs
    override suspend fun setTriggerCooldownMs(cooldownMs: Int) {
        prefs.edit().putInt("trigger_cooldown_ms", cooldownMs).apply()
        _triggerCooldownMs.value = cooldownMs
    }

    // ── Ambient list serialization ─────────────────────

    // ── 播放界面特效 ─────────────────────────────────

    private val _playEffectsEnabled = MutableStateFlow(prefs.getBoolean("play_effects", true))

    override fun getPlayEffectsEnabled(): Boolean = _playEffectsEnabled.value

    override fun getPlayEffectsEnabledFlow(): Flow<Boolean> = _playEffectsEnabled

    override suspend fun setPlayEffectsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("play_effects", enabled).apply()
        _playEffectsEnabled.value = enabled
    }

    private fun loadAmbientList(): List<String> {
        return try {
            val json = prefs.getString("ambient_audios", null) ?: return emptyList()
            val arr = JSONArray(json)
            (0 until arr.length()).map { i -> arr.optString(i, "") }.filter { it.isNotEmpty() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveAmbientList(list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs.edit().putString("ambient_audios", arr.toString()).apply()
    }

    // ── 环境音渐入渐出 ─────────────────────────────────

    private val _ambientFadeEnabled = MutableStateFlow(prefs.getBoolean("ambient_fade", false))
    override fun getAmbientFadeEnabled(): Flow<Boolean> = _ambientFadeEnabled
    override suspend fun setAmbientFadeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("ambient_fade", enabled).apply()
        _ambientFadeEnabled.value = enabled
    }

    // ── 淡出模式 ───────────────────────────────────────

    private val _fadeOutMode = MutableStateFlow(prefs.getInt("fade_out_mode", 0))
    override fun getFadeOutMode(): Flow<Int> = _fadeOutMode
    override suspend fun setFadeOutMode(mode: Int) {
        prefs.edit().putInt("fade_out_mode", mode).apply()
        _fadeOutMode.value = mode
    }

    // ── 记忆播放 ───────────────────────────────────────

    private val _rememberPlayback = MutableStateFlow(prefs.getBoolean("remember_playback", true))
    override fun getRememberPlayback(): Flow<Boolean> = _rememberPlayback
    override suspend fun setRememberPlayback(enabled: Boolean) {
        prefs.edit().putBoolean("remember_playback", enabled).apply()
        _rememberPlayback.value = enabled
    }

    // ── 播放设置 ───────────────────────────────────────

    private val _bluetoothStop = MutableStateFlow(prefs.getBoolean("bluetooth_stop", true))
    override fun getBluetoothStopEnabled(): Flow<Boolean> = _bluetoothStop
    override suspend fun setBluetoothStopEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("bluetooth_stop", enabled).apply()
        _bluetoothStop.value = enabled
    }

    private val _bluetoothResume = MutableStateFlow(prefs.getBoolean("bluetooth_resume", false))
    override fun getBluetoothResumeEnabled(): Flow<Boolean> = _bluetoothResume
    override suspend fun setBluetoothResumeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("bluetooth_resume", enabled).apply()
        _bluetoothResume.value = enabled
    }

    private val _pauseOnOtherAudio = MutableStateFlow(prefs.getBoolean("pause_on_other_audio", true))
    override fun getPauseOnOtherAudio(): Flow<Boolean> = _pauseOnOtherAudio
    override suspend fun setPauseOnOtherAudio(enabled: Boolean) {
        prefs.edit().putBoolean("pause_on_other_audio", enabled).apply()
        _pauseOnOtherAudio.value = enabled
    }

    private val _seekTimeSeconds = MutableStateFlow(prefs.getInt("seek_time_seconds", 15))
    override fun getSeekTimeSeconds(): Flow<Int> = _seekTimeSeconds
    override suspend fun setSeekTimeSeconds(seconds: Int) {
        prefs.edit().putInt("seek_time_seconds", seconds.coerceIn(5, 30)).apply()
        _seekTimeSeconds.value = seconds.coerceIn(5, 30)
    }

    private val _volumeFadeMs = MutableStateFlow(prefs.getInt("volume_fade_ms", 0))
    override fun getVolumeFadeMs(): Flow<Int> = _volumeFadeMs
    override suspend fun setVolumeFadeMs(ms: Int) {
        prefs.edit().putInt("volume_fade_ms", ms).apply()
        _volumeFadeMs.value = ms
    }

    // ── 歌词设置 ───────────────────────────────────────
    // 字体大小/行间距按播放页风格区分：0 = 沉浸模式，1 = 正常模式。
    // 旧版本只有单一值（lyrics_font_size / lyrics_line_spacing），迁移时作为两模式的初始值。

    private val _lyricsFontSizeImmersive = MutableStateFlow(
        prefs.getInt("lyrics_font_size_immersive", prefs.getInt("lyrics_font_size", 16))
    )
    private val _lyricsFontSizeNormal = MutableStateFlow(
        prefs.getInt("lyrics_font_size_normal", prefs.getInt("lyrics_font_size", 16))
    )
    override fun getLyricsFontSize(mode: Int): Flow<Int> =
        if (mode == 1) _lyricsFontSizeNormal else _lyricsFontSizeImmersive
    override suspend fun setLyricsFontSize(mode: Int, sp: Int) {
        val clamped = sp.coerceIn(10, 32)
        if (mode == 1) {
            prefs.edit().putInt("lyrics_font_size_normal", clamped).apply()
            _lyricsFontSizeNormal.value = clamped
        } else {
            prefs.edit().putInt("lyrics_font_size_immersive", clamped).apply()
            _lyricsFontSizeImmersive.value = clamped
        }
    }

    private val _lyricsShadow = MutableStateFlow(prefs.getBoolean("lyrics_shadow", false))
    override fun getLyricsShadowEnabled(): Flow<Boolean> = _lyricsShadow
    override suspend fun setLyricsShadowEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("lyrics_shadow", enabled).apply()
        _lyricsShadow.value = enabled
    }

    private val _lyricsLineSpacingImmersive = MutableStateFlow(
        prefs.getFloat("lyrics_line_spacing_immersive", prefs.getFloat("lyrics_line_spacing", 1.5f))
    )
    private val _lyricsLineSpacingNormal = MutableStateFlow(
        prefs.getFloat("lyrics_line_spacing_normal", prefs.getFloat("lyrics_line_spacing", 1.5f))
    )
    override fun getLyricsLineSpacing(mode: Int): Flow<Float> =
        if (mode == 1) _lyricsLineSpacingNormal else _lyricsLineSpacingImmersive
    override suspend fun setLyricsLineSpacing(mode: Int, spacing: Float) {
        val clamped = spacing.coerceIn(1f, 3f)
        if (mode == 1) {
            prefs.edit().putFloat("lyrics_line_spacing_normal", clamped).apply()
            _lyricsLineSpacingNormal.value = clamped
        } else {
            prefs.edit().putFloat("lyrics_line_spacing_immersive", clamped).apply()
            _lyricsLineSpacingImmersive.value = clamped
        }
    }

    private val _lyricsDisplayArea = MutableStateFlow(prefs.getInt("lyrics_display_area", 0))
    override fun getLyricsDisplayArea(): Flow<Int> = _lyricsDisplayArea
    override suspend fun setLyricsDisplayArea(area: Int) {
        prefs.edit().putInt("lyrics_display_area", area).apply()
        _lyricsDisplayArea.value = area
    }

    private val _lyricsAlignment = MutableStateFlow(prefs.getInt("lyrics_alignment", 0))
    override fun getLyricsAlignment(): Flow<Int> = _lyricsAlignment
    override suspend fun setLyricsAlignment(alignment: Int) {
        prefs.edit().putInt("lyrics_alignment", alignment).apply()
        _lyricsAlignment.value = alignment
    }

    private val _lyricsMode = MutableStateFlow(prefs.getInt("lyrics_mode", 0))
    override fun getLyricsMode(): Flow<Int> = _lyricsMode
    override suspend fun setLyricsMode(mode: Int) {
        prefs.edit().putInt("lyrics_mode", mode).apply()
        _lyricsMode.value = mode
    }

    private val _lyricsScrollStyle = MutableStateFlow(prefs.getInt("lyrics_scroll_style", 0))
    override fun getLyricsScrollStyle(): Flow<Int> = _lyricsScrollStyle
    override suspend fun setLyricsScrollStyle(style: Int) {
        prefs.edit().putInt("lyrics_scroll_style", style).apply()
        _lyricsScrollStyle.value = style
    }

    private val _lyricCaptionMode = MutableStateFlow(prefs.getInt("lyric_caption_mode", 0))
    override fun getLyricCaptionMode(): Flow<Int> = _lyricCaptionMode
    override suspend fun setLyricCaptionMode(mode: Int) {
        val value = mode.coerceIn(0, com.asmrhelper.util.LyricCaptionMode.entries.lastIndex)
        prefs.edit().putInt("lyric_caption_mode", value).apply()
        _lyricCaptionMode.value = value
    }

    private val _appFontPath = MutableStateFlow(prefs.getString("app_font_path", null))
    override fun getAppFontPath(): Flow<String?> = _appFontPath
    override suspend fun setAppFontPath(path: String?) {
        if (path != null) prefs.edit().putString("app_font_path", path).apply()
        else prefs.edit().remove("app_font_path").apply()
        _appFontPath.value = path
    }

    // ── 音量阈值 ───────────────────────────────────────

    private val _volumeThresholdMode = MutableStateFlow(prefs.getInt("volume_threshold_mode", 0))
    override fun getVolumeThresholdMode(): Flow<Int> = _volumeThresholdMode
    override suspend fun setVolumeThresholdMode(mode: Int) {
        prefs.edit().putInt("volume_threshold_mode", mode).apply()
        _volumeThresholdMode.value = mode
    }

    private val _minThresholdDb = MutableStateFlow(prefs.getInt("min_threshold_db", -40))
    override fun getMinThresholdDb(): Flow<Int> = _minThresholdDb
    override suspend fun setMinThresholdDb(db: Int) {
        prefs.edit().putInt("min_threshold_db", db.coerceIn(-60, 0)).apply()
        _minThresholdDb.value = db.coerceIn(-60, 0)
    }

    private val _maxThresholdDb = MutableStateFlow(prefs.getInt("max_threshold_db", -10))
    override fun getMaxThresholdDb(): Flow<Int> = _maxThresholdDb
    override suspend fun setMaxThresholdDb(db: Int) {
        prefs.edit().putInt("max_threshold_db", db.coerceIn(-40, 0)).apply()
        _maxThresholdDb.value = db.coerceIn(-40, 0)
    }

    // ── 音乐音源 ───────────────────────────────────────

    override fun getActiveSourceId(): Flow<String> = _activeSourceId

    override suspend fun setActiveSourceId(id: String) {
        prefs.edit().putString("music_active_source", id).apply()
        _activeSourceId.value = id
    }

    // ── 音乐平台登录态 ───────────────────────────────────

    override fun getMusicLogin(sourceId: String): MusicLogin {
        val json = prefs.getString("music_login_$sourceId", null) ?: return MusicLogin()
        return try {
            val obj = org.json.JSONObject(json)
            MusicLogin(
                cookie = obj.optString("cookie"),
                nickname = obj.optString("nickname"),
                loginTime = obj.optLong("loginTime", 0L),
                uid = obj.optString("uid", ""),
                refreshedAt = obj.optLong("refreshedAt", 0L)
            )
        } catch (_: Exception) {
            MusicLogin()
        }
    }

    override fun setMusicLogin(sourceId: String, login: MusicLogin) {
        val obj = org.json.JSONObject()
        obj.put("cookie", login.cookie)
        obj.put("nickname", login.nickname)
        obj.put("loginTime", login.loginTime)
        obj.put("uid", login.uid)
        obj.put("refreshedAt", login.refreshedAt)
        prefs.edit().putString("music_login_$sourceId", obj.toString()).apply()
    }

    override suspend fun clearMusicLogin(sourceId: String) {
        prefs.edit().remove("music_login_$sourceId").apply()
    }

    // ── 播放页背景 / 音质 / 歌词偏移 ─────────────────────

    private val _playbackBackgroundMode = MutableStateFlow(
        prefs.getString("playback_bg_mode", "BLURRED_COVER") ?: "BLURRED_COVER"
    )
    override fun getPlaybackBackgroundMode(): Flow<String> = _playbackBackgroundMode
    override suspend fun setPlaybackBackgroundMode(mode: String) {
        prefs.edit().putString("playback_bg_mode", mode).apply()
        _playbackBackgroundMode.value = mode
    }

    private val _backgroundContrastMode = MutableStateFlow(prefs.getBoolean("playback_bg_contrast", false))
    override fun getBackgroundContrastMode(): Flow<Boolean> = _backgroundContrastMode
    override suspend fun setBackgroundContrastMode(enabled: Boolean) {
        prefs.edit().putBoolean("playback_bg_contrast", enabled).apply()
        _backgroundContrastMode.value = enabled
    }

    private val _playbackQuality = MutableStateFlow(
        prefs.getString("playback_quality", "excellent") ?: "excellent"
    )
    override fun getPlaybackQuality(): Flow<String> = _playbackQuality
    override suspend fun setPlaybackQuality(quality: String) {
        prefs.edit().putString("playback_quality", quality).apply()
        _playbackQuality.value = quality
    }

    private val _lyricOffsetMs = MutableStateFlow(prefs.getInt("lyric_offset_ms", 0))
    override fun getLyricOffsetMs(): Flow<Int> = _lyricOffsetMs
    override suspend fun setLyricOffsetMs(offsetMs: Int) {
        prefs.edit().putInt("lyric_offset_ms", offsetMs).apply()
        _lyricOffsetMs.value = offsetMs
    }

    // ── 发现页模块显示开关 ───────────────────────────────

    private val _discoverHiddenModules = MutableStateFlow(
        prefs.getStringSet("discover_hidden_modules", emptySet())?.toSet() ?: emptySet()
    )
    override fun getDiscoverHiddenModules(): Flow<Set<String>> = _discoverHiddenModules
    override suspend fun setDiscoverModuleHidden(module: String, hidden: Boolean) {
        val set = _discoverHiddenModules.value.toMutableSet()
        if (hidden) set.add(module) else set.remove(module)
        prefs.edit().putStringSet("discover_hidden_modules", set).apply()
        _discoverHiddenModules.value = set
    }

    // ── 外观与主题：背景图模糊化 ───────────────────────────

    private val _blurBackgroundImage = MutableStateFlow(prefs.getBoolean("blur_bg_image", false))
    override fun getBlurBackgroundImage(): Flow<Boolean> = _blurBackgroundImage
    override suspend fun setBlurBackgroundImage(enabled: Boolean) {
        prefs.edit().putBoolean("blur_bg_image", enabled).apply()
        _blurBackgroundImage.value = enabled
    }

    // ── 外观与主题：透明磨砂质感 ───────────────────────────

    private val _frostedGlassEnabled = MutableStateFlow(prefs.getBoolean("frosted_glass", false))
    override fun getFrostedGlassEnabled(): Flow<Boolean> = _frostedGlassEnabled
    override suspend fun setFrostedGlassEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("frosted_glass", enabled).apply()
        _frostedGlassEnabled.value = enabled
    }

    // ── 个人偏好：自动播放 ────────────────────────────────

    private val _autoPlayEnabled = MutableStateFlow(prefs.getBoolean("auto_play", false))
    override fun getAutoPlayEnabled(): Flow<Boolean> = _autoPlayEnabled
    override suspend fun setAutoPlayEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("auto_play", enabled).apply()
        _autoPlayEnabled.value = enabled
    }

    // ── 个人偏好：从最近任务清除时结束进程 ─────────────────

    private val _killOnTaskRemoved = MutableStateFlow(prefs.getBoolean("kill_on_task_removed", false))
    override fun getKillOnTaskRemoved(): Flow<Boolean> = _killOnTaskRemoved
    override suspend fun setKillOnTaskRemoved(enabled: Boolean) {
        prefs.edit().putBoolean("kill_on_task_removed", enabled).apply()
        _killOnTaskRemoved.value = enabled
    }

    // ── 无障碍：显示大小缩放 ──────────────────────────────

    private val _displayScale = MutableStateFlow(prefs.getFloat("display_scale", 1.0f))
    override fun getDisplayScale(): Flow<Float> = _displayScale
    override suspend fun setDisplayScale(scale: Float) {
        prefs.edit().putFloat("display_scale", scale).apply()
        _displayScale.value = scale
    }

    // ── 个人偏好：隐藏状态栏 ──────────────────────────────

    private val _hideStatusBar = MutableStateFlow(prefs.getBoolean("hide_status_bar", false))
    override fun getHideStatusBar(): Flow<Boolean> = _hideStatusBar
    override suspend fun setHideStatusBar(enabled: Boolean) {
        prefs.edit().putBoolean("hide_status_bar", enabled).apply()
        _hideStatusBar.value = enabled
    }
}

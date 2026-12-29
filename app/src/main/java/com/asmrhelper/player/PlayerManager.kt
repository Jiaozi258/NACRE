package com.asmrhelper.player

import android.os.SystemClock
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.asmrhelper.data.music.bilibili.BilibiliMusicSource
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.asmrhelper.R
import com.asmrhelper.data.music.MusicSourceManager
import com.asmrhelper.data.music.isRemoteSong
import com.asmrhelper.domain.model.Audio
import com.asmrhelper.data.local.db.entity.historyPath
import com.asmrhelper.domain.model.LoopMode
import com.asmrhelper.domain.model.PlayerState
import com.asmrhelper.util.PlaylistStateCodec
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.asmrhelper.di.MainPlayer
import com.asmrhelper.di.BackgroundPlayer
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlayerManager @Inject constructor(
    @MainPlayer private val mainPlayer: ExoPlayer,
    @BackgroundPlayer private val backgroundPlayer: ExoPlayer,
    @ApplicationContext private val context: Context,
    private val playHistoryRepository: com.asmrhelper.data.repository.PlayHistoryRepositoryImpl,
    private val audioFocusManager: AudioFocusManager,
    private val audioDeviceMonitor: AudioDeviceMonitor,
    private val musicSourceManager: MusicSourceManager
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    internal val mixer = LayerMixer(context, scope)
    private var resumeLayers = false
    private var masterGain = 1f
    private var output: Float = 1f
        set(value) {
            field = value.coerceIn(0f, 1f)
            mainPlayer.volume = field * masterGain
        }

    internal fun master(value: Float) {
        masterGain = value.coerceIn(0f, 1f)
        output = output
    }

    internal fun mix(layers: List<Layer>, resource: (String) -> Int) {
        cancelAmbientTransition()
        backgroundPlayer.pause()
        audioFocusManager.requestFocus()
        startMediaServiceIfNeeded()
        mixer.apply(layers, resource)
    }

    internal val books by lazy {
        com.asmrhelper.ui.studio.XimaPlayback(context, scope) {
            pendingTrack?.cancel()
            resumeMainOnFocus = false
            pausedByDeviceDisconnect = false
            cancelMainTransition()
            mainPlayer.pause()
            output = focusGain
            startMediaServiceIfNeeded()
        }
    }

    internal fun mediaState() = books.session.value ?: state.value

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var currentPlaylist: List<Audio> = emptyList()
    private var currentIndex: Int = -1
    private var pendingTrack: Job? = null
    private var savedPlaylist: List<Audio>? = null
    private var saveJob: Job? = null

    // 随机播放历史栈：记录每次随机切歌前的索引，「上一首」据此回到真正听过的上一首。
    private val shuffleHistory = ArrayDeque<Int>()

    // 电台（私人FM）自动续播：当前队列是否为电台队列，以及播完/接近末尾时拉新歌的回调。
    private var isRadioQueue = false
    private var radioRefiller: (suspend () -> List<Audio>)? = null
    private var radioRefill: Job? = null
    private fun resetRadio(enabled: Boolean) {
        radioRefill?.cancel()
        radioRefill = null
        isRadioQueue = enabled
    }

    // 音频焦点丢失前的播放状态，用于重新获得焦点后恢复
    private var resumeMainOnFocus = false
    private var resumeBackgroundOnFocus = false
    // 因设备断开而暂停（连接耳机时按设置续播）
    private var pausedByDeviceDisconnect = false
    // 在线歌曲流 URL 过期后的重解析重试计数（播约半小时失效时自动换新地址续播）
    private var remoteRetryCount = 0
    private val maxRemoteRetry = 2

    // External state change listener (e.g., for MediaService notification updates)
    private var onStateChanged: ((PlayerState) -> Unit)? = null

    fun setStateListener(listener: ((PlayerState) -> Unit)?) {
        onStateChanged = listener
    }

    /** 设置电台（私人FM）续播回调：队列接近末尾时调用它拉取新一批已解析好 URL 的歌曲。 */
    fun setRadioRefiller(refiller: (suspend () -> List<Audio>)?) {
        radioRefiller = refiller
    }

    // ── Playback state persistence ──────────────────────────
    // Survives process death so the service can resume after
    // being killed by aggressive OEM power management.

    private val prefs = context.getSharedPreferences("asmr_player_state", Context.MODE_PRIVATE)
    private val settingsPrefs = context.getSharedPreferences("asmr_settings", Context.MODE_PRIVATE)

    // ── Settings helpers ─────────────────────────────────
    private fun isRememberPlaybackEnabled(): Boolean = settingsPrefs.getBoolean("remember_playback", true)
    private fun isAmbientFadeEnabled(): Boolean = settingsPrefs.getBoolean("ambient_fade", false)
    private fun getFadeOutMode(): Int = settingsPrefs.getInt("fade_out_mode", 0)
    // 其他应用播放音频时是否暂停（关闭则降音而非暂停）
    private fun isPauseOnOtherAudioEnabled(): Boolean = settingsPrefs.getBoolean("pause_on_other_audio", true)
    // Before the two settings were split, both used volume_fade_ms.
    private fun getVolumeFadeMs(): Int = settingsPrefs.getInt("volume_fade_ms", 0)

    /** Save last-played audio so the service can resume after restart.
     *  Respects the "remember playback" setting — disabled means no memory. */
    private fun saveLastPlayback(audio: Audio) {
        if (!isRememberPlaybackEnabled()) return
        prefs.edit()
            .putLong("last_id", audio.id)
            // 在线歌曲的 filePath 是临时流 URL（会过期），不持久化；恢复时按 source 动态重解析
            .putString("last_file_path", if (audio.isRemoteSong()) "" else audio.filePath)
            .putString("last_title", audio.title)
            .putString("last_artist", audio.artist)
            .putLong("last_duration_ms", audio.durationMs)
            .putString("last_cover_url", audio.coverUrl ?: "")
            .putString("last_source_id", audio.sourceId)
            .putString("last_source_song_id", audio.sourceSongId ?: "")
            .apply()
    }

    private fun saveLastPosition(positionMs: Long) {
        if (!isRememberPlaybackEnabled()) return
        prefs.edit().putLong("last_position_ms", positionMs).apply()
    }

    private fun loadLastPosition(): Long = prefs.getLong("last_position_ms", 0L)

    private fun clearSavedPlayback() {
        saveJob?.cancel()
        savedPlaylist = null
        prefs.edit()
            .remove("last_file_path")
            .remove("last_position_ms")
            .remove("playlist_json")
            .remove("playlist_index")
            .remove("loop_mode")
            .remove("was_playing")
            .apply()
    }

    /** Load saved playback info. Returns null if nothing was saved. */
    fun loadLastPlayback(): Audio? {
        val path = prefs.getString("last_file_path", null) ?: return null
        val title = prefs.getString("last_title", "") ?: context.getString(R.string.common_unknown)
        val artist = prefs.getString("last_artist", "") ?: ""
        val duration = prefs.getLong("last_duration_ms", 0L)
        val coverUrl = prefs.getString("last_cover_url", "")?.takeIf { it.isNotBlank() }
        val sourceId = prefs.getString("last_source_id", "") ?: ""
        val sourceSongId = prefs.getString("last_source_song_id", "")?.takeIf { it.isNotBlank() }
        val id = prefs.getLong("last_id", 0L)
        return Audio(
            id = id,
            title = title,
            artist = artist,
            filePath = path,
            durationMs = duration,
            isFavorite = false,
            coverUrl = coverUrl,
            sourceId = sourceId,
            sourceSongId = sourceSongId
        )
    }

    /** 在线歌曲 → 重新解析流 URL 作为 filePath；本地歌曲原样返回，解析失败返回 null。 */
    private suspend fun resolveRemoteUrlOrNull(audio: Audio, retry: Int = 0): Audio? {
        if (!audio.isRemoteSong()) return audio
        val source = musicSourceManager.sourceForId(audio.sourceId) ?: return null
        val songId = audio.sourceSongId ?: audio.id.toString()
        val quality = settingsPrefs.getString("playback_quality", "excellent") ?: "excellent"
        val url = try {
            if (source is BilibiliMusicSource && retry > 0)
                source.resolve(songId, failed = audio.filePath)
            else source.getSongUrl(songId, quality).first()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) { null }
        return if (url.isNullOrBlank()) null else audio.copy(filePath = url)
    }

    private fun showUnplayableToast(bili: Boolean = false) {
        _state.update { it.copy(isPlaying = false) }
        android.widget.Toast.makeText(
            context,
            context.getString(if (bili) R.string.bili_hint else R.string.play_error_unplayable),
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }

    /** 序列化当前播放队列（含元数据），供重启后恢复完整队列而非仅最后一首。 */
    private fun savePlaylistState() {
        if (!isRememberPlaybackEnabled()) return
        if (currentPlaylist.isEmpty() || currentIndex < 0) return
        val queue = currentPlaylist
        fun persist(encoded: String?) {
            val editor = prefs.edit()
            if (encoded != null) editor.putString("playlist_json", encoded)
            editor.putInt("playlist_index", currentIndex)
                .putString("loop_mode", _state.value.loopMode.name)
                .apply()
            savedPlaylist = queue
        }
        if (queue === savedPlaylist) {
            persist(null)
            return
        }
        saveJob?.cancel()
        saveJob = scope.launch {
            val encoded = kotlinx.coroutines.withContext(Dispatchers.Default) {
                PlaylistStateCodec.encode(queue.map { if (it.isRemoteSong()) it.copy(filePath = "") else it })
            }
            // Never pair a previous queue with a newly selected index.
            if (queue === currentPlaylist && isRememberPlaybackEnabled()) persist(encoded)
        }
    }

    /** 持久化循环模式（独立于队列，队列为空时也生效）。 */
    private fun saveLoopMode() {
        if (!isRememberPlaybackEnabled()) return
        prefs.edit().putString("loop_mode", _state.value.loopMode.name).apply()
    }

    private fun loadPlaylistState(): List<Audio> {
        val json = prefs.getString("playlist_json", null) ?: return emptyList()
        return PlaylistStateCodec.decode(json, context.getString(R.string.common_unknown))
    }

    /** 恢复保存的完整播放队列，返回应定位到的当前曲目；无队列则回退到单曲。 */
    private fun restoreSavedQueue(): Audio? {
        val playlist = loadPlaylistState()
        if (playlist.isEmpty()) return loadLastPlayback()
        currentPlaylist = playlist
        savedPlaylist = playlist
        currentIndex = prefs.getInt("playlist_index", 0).coerceIn(0, playlist.size - 1)
        _state.update { it.copy(playlist = currentPlaylist, playlistIndex = currentIndex) }
        prefs.getString("loop_mode", null)?.let { name ->
            runCatching { LoopMode.valueOf(name) }.getOrNull()?.let { mode ->
                _state.update { it.copy(loopMode = mode) }
            }
        }
        return playlist[currentIndex]
    }

    /** Resume the last-played audio. Called by the service after process-death restart.
     *  Does NOT re-start the service (caller is already the service). */
    fun resumeLastPlayback() {
        if (books.session.value != null) return
        val audio = restoreSavedQueue() ?: return
        pendingTrack?.cancel()
        pendingTrack = scope.launch {
            val toPlay = if (audio.isRemoteSong() && audio.filePath.isBlank()) {
                resolveRemoteUrlOrNull(audio) ?: return@launch
            } else audio
            if (!isActive) return@launch
            cancelMainTransition()
            output = focusGain
            val mediaItem = MediaItem.fromUri(toPlay.filePath)
            mainPlayer.setMediaItem(mediaItem)
            mainPlayer.prepare()
            mainPlayer.seekTo(loadLastPosition())
            audioFocusManager.requestFocus()
            mainPlayer.play()
            _state.update { it.copy(currentAudio = toPlay, isPlaying = true) }
        }
    }

    /** 进程被杀时是否处于播放中，用于前台服务重启后判断是否续播。
     *  「自动播放」为主开关：关闭时任何自动续播（含进程被杀后的重启续播）都不发生，
     *  避免用户明明关掉了自动播放，打开软件却还是自己出声。 */
    fun shouldResumeAfterProcessDeath(): Boolean =
        settingsPrefs.getBoolean("auto_play", false) &&
        isRememberPlaybackEnabled() &&
        prefs.getBoolean("was_playing", false)

    /** 「自动播放」：打开软件后若设置开启且有上次播放记录，则自动续播（默认关闭）。
     *  已在播放或无可续播记录（如关闭了记忆播放）则无动作。 */
    fun autoPlayIfEnabled() {
        if (!settingsPrefs.getBoolean("auto_play", false)) return
        if (mainPlayer.isPlaying) return
        if (_state.value.currentAudio == null) return
        // 正常播放需前台服务保活；resumeLastPlayback 自身不启动服务（服务重启路径专用）
        startMediaServiceIfNeeded()
        resumeLastPlayback()
    }

    init {
        // ── 音频焦点：统一管理主播放器与环境音的暂停/恢复 ──
        audioFocusManager.onFocusLost = {
            if (isPauseOnOtherAudioEnabled()) {
                resumeLayers = mixer.active.value && !mixer.paused
                mixer.pause()
                resumeMainOnFocus = mainPlayer.isPlaying && !pausingMain
                resumeBackgroundOnFocus = backgroundPlayer.playWhenReady && !pausingAmbient
                cancelMainTransition()
                cancelAmbientTransition()
                mainPlayer.pause()
                output = focusGain
                backgroundPlayer.pause()
                _state.update { it.copy(isPlaying = false, isBackgroundPlaying = false) }
            } else {
                // 设置关闭：不暂停，仅降音，待其它应用结束再恢复
                focusGain = 0.2f
                output = focusGain
                setAmbientGain(ambientGain)
            }
        }
        audioFocusManager.onFocusDuck = {
            focusGain = 0.2f
            output = focusGain
            setAmbientGain(ambientGain)
        }
        audioFocusManager.onFocusGained = {
            focusGain = 1f
            mixer.focus = 1f
            if (resumeLayers) mixer.resume()
            resumeLayers = false
            if (volumeFadeJob?.isActive != true) output = focusGain
            setAmbientGain(ambientGain)
            if (resumeMainOnFocus) {
                resumeMainOnFocus = false
                if (mainPlayer.playbackState == Player.STATE_ENDED) mainPlayer.seekTo(0)
                mainPlayer.play()
            }
            if (resumeBackgroundOnFocus) {
                resumeBackgroundOnFocus = false
                startAmbientEnvelope()
                backgroundPlayer.play()
            }
        }

        // ── 设备接入/移除：断开设备停止播放，连接耳机续播 ──
        audioDeviceMonitor.onDeviceDisconnected = {
            if (books.session.value != null) books.pause()
            resumeLayers = false
            mixer.stop(true)
            if (mainPlayer.playWhenReady || backgroundPlayer.playWhenReady) {
                pausedByDeviceDisconnect = mainPlayer.playWhenReady && !pausingMain
                resumeMainOnFocus = false
                resumeBackgroundOnFocus = false
                cancelMainTransition()
                cancelAmbientTransition()
                mainPlayer.pause()
                output = focusGain
                backgroundPlayer.pause()
                _state.update { it.copy(isPlaying = false, isBackgroundPlaying = false) }
            }
        }
        audioDeviceMonitor.onDeviceConnected = {
            if (pausedByDeviceDisconnect) {
                pausedByDeviceDisconnect = false
                if (_state.value.currentAudio != null && mainPlayer.playbackState != Player.STATE_IDLE) {
                    if (mainPlayer.playbackState == Player.STATE_ENDED) mainPlayer.seekTo(0)
                    mainPlayer.play()
                }
            }
        }
        audioDeviceMonitor.start()

        // ── 记忆播放：恢复上次的播放队列 + 位置 ──
        // 修复"假保留"问题：之前只恢复单曲、丢弃了整个播放队列，导致重启后
        // 上一首/下一首没反应。现在恢复完整队列 + 当前索引。
        if (isRememberPlaybackEnabled()) {
            val saved = restoreSavedQueue()
            if (saved != null) {
                _state.update { it.copy(currentAudio = saved, durationMs = saved.durationMs) }
                if (saved.isRemoteSong() && saved.filePath.isBlank()) {
                    pendingTrack = scope.launch {
                        val toPlay = resolveRemoteUrlOrNull(saved) ?: return@launch
                        if (!isActive) return@launch
                        _state.update { it.copy(currentAudio = toPlay) }
                        val mediaItem = MediaItem.fromUri(toPlay.filePath)
                        mainPlayer.setMediaItem(mediaItem)
                        mainPlayer.prepare()
                        mainPlayer.seekTo(loadLastPosition())
                    }
                } else {
                    val mediaItem = MediaItem.fromUri(saved.filePath)
                    mainPlayer.setMediaItem(mediaItem)
                    mainPlayer.prepare()
                    mainPlayer.seekTo(loadLastPosition())
                }
            }
        } else {
            clearSavedPlayback()
        }

        // UI state may optimistically report playing while a stream is buffering.
        // Only a decoder callback should wake the suspended position clock.
        val resumed = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
        mainPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) resumed.trySend(Unit)
                if (isPlaying && _state.value.currentAudio?.sourceId == "bilibili") {
                    (musicSourceManager.sourceForId("bilibili") as? BilibiliMusicSource)
                        ?.report(R.string.bili_stream, context.getString(R.string.bili_playing))
                }
                _state.update { it.copy(isPlaying = isPlaying) }
                // 暂停时立即保存进度，实现精准定位
                if (!isPlaying) {
                    saveLastPosition(mainPlayer.currentPosition)
                }
                // 持久化播放状态，供进程被杀后判断是否应续播
                if (isRememberPlaybackEnabled()) {
                    prefs.edit().putBoolean("was_playing", isPlaying).apply()
                }
            }

            // Also publish paused seeks and newly prepared durations while
            // the periodic playback clock is suspended.
            override fun onEvents(player: Player, events: Player.Events) {
                if (events.contains(Player.EVENT_POSITION_DISCONTINUITY) ||
                    events.contains(Player.EVENT_TIMELINE_CHANGED) ||
                    events.contains(Player.EVENT_IS_PLAYING_CHANGED) ||
                    events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED)) {
                    val position = player.currentPosition.coerceAtLeast(0)
                    val duration = player.duration.takeIf { it > 0 }
                    _state.update { it.copy(progressMs=position,durationMs=duration ?: it.durationMs) }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && incoming == null && pendingTrack?.isActive != true) {
                    handlePlaybackEnded()
                }
            }

            @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
            override fun onPlayerError(error: PlaybackException) {
                if (incoming != null) return
                val audio = _state.value.currentAudio
                val bili = if (audio?.sourceId == "bilibili")
                    musicSourceManager.sourceForId("bilibili") as? BilibiliMusicSource else null
                if (bili != null) {
                    val http = generateSequence<Throwable>(error) { it.cause }.take(8)
                        .filterIsInstance<androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException>()
                        .firstOrNull()?.responseCode
                    bili.report(R.string.bili_stream, if (http == 403) context.getString(R.string.bili_cdn_denied) else http?.let { "HTTP $it" } ?: error.errorCodeName)
                    if (http == 401 || http == 412 || http == 429) {
                        showUnplayableToast(true)
                        return
                    }
                }
                if (audio != null && audio.isRemoteSong() && remoteRetryCount < maxRemoteRetry) {
                    // 在线歌曲流地址过期（播约半小时失效）：重解析换新地址后从原位置续播
                    remoteRetryCount++
                    val resumePos = _state.value.progressMs
                    // A user-selected track may already be loading when the old stream fails.
                    if (pendingTrack?.isActive == true) return
                    pendingTrack = scope.launch {
                        val resolved = resolveRemoteUrlOrNull(audio, remoteRetryCount)
                        if (!isActive || _state.value.currentAudio !== audio) return@launch
                        if (resolved != null) {
                            val mediaItem = MediaItem.fromUri(resolved.filePath)
                            mainPlayer.setMediaItem(mediaItem)
                            mainPlayer.prepare()
                            mainPlayer.seekTo(resumePos)
                            mainPlayer.play()
                            _state.update { it.copy(currentAudio = resolved) }
                        } else {
                            remoteRetryCount = maxRemoteRetry
                            showUnplayableToast(bili != null)
                        }
                    }
                } else {
                    showUnplayableToast(bili != null)
                }
            }
        })

        // Keep isBackgroundPlaying in sync with actual background player state
        backgroundPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) resumed.trySend(Unit)
                _state.update { it.copy(isBackgroundPlaying = isPlaying) }
            }
        })

        // 更新进度（200ms 节流），并周期保存播放位置（每 5 秒一次）
        var lastPosSave = 0L
        val garden=context.getSharedPreferences("pearl_town_v1",Context.MODE_PRIVATE)
        var tick=android.os.SystemClock.elapsedRealtime()
        var pendingTime=0L
        scope.launch {
            while (true) {
                val elapsed=android.os.SystemClock.elapsedRealtime()
                val playing=mainPlayer.isPlaying || backgroundPlayer.isPlaying
                if(playing)pendingTime+=(elapsed-tick).coerceIn(0L,1000L)
                tick=elapsed
                if(pendingTime>=15000 || (!playing && pendingTime>0)){
                    garden.edit().putLong("leisure",garden.getLong("leisure",0)+pendingTime).apply()
                    pendingTime=0
                }
                val current = mainPlayer.currentPosition
                val dur = mainPlayer.duration
                if (current >= 0 || dur > 0) {
                    // 切片循环：超过 B 点则跳回 A 点
                    if (sliceStartMs >= 0 && sliceEndMs > sliceStartMs && current > sliceEndMs) {
                        mainPlayer.seekTo(sliceStartMs)
                    }
                    _state.update {
                        it.copy(
                            progressMs = current.coerceAtLeast(0),
                            durationMs = dur.takeIf { d -> d > 0 } ?: it.durationMs
                        )
                    }
                    if (mainPlayer.isPlaying && current > 0L &&
                        kotlin.math.abs(current - lastPosSave) >= 5000L) {
                        lastPosSave = current
                        saveLastPosition(current)
                    }
                }
                // Share one clock with the end-of-track fade. Don't keep polling
                // either decoder five times a second when both are stopped.
                if (pendingFadeOutAtEnd && mainPlayer.isPlaying && dur > 0L && dur-current < fadeOutDurationMs) {
                    pendingFadeOutAtEnd = false
                    startPauseRamp((dur-current).coerceAtLeast(1L))
                }
                if (playing) delay(200L) else {
                    resumed.receive()
                    tick=android.os.SystemClock.elapsedRealtime()
                }
            }
        }

        // Notify external listeners of state changes
        scope.launch {
            kotlinx.coroutines.flow.combine(_state, books.session) { state, book -> book ?: state }
                .collect { state -> onStateChanged?.invoke(state) }
        }
    }

    private var ambientEnvelope: Job? = null
    private var ambientExit: Job? = null
    private var ambientGain = 1f
    private var focusGain = 1f
        set(value) { field = value; mixer.focus = value }
    private var ambientPath: String? = null
    private var pausingAmbient = false

    private fun ambientDuration() = PlaybackFade.ambientMs(settingsPrefs.getInt("ambient_fade_ms", 800))

    private fun setAmbientGain(value: Float) {
        ambientGain = value
        val output = value * focusGain
        if (backgroundPlayer.volume != output) backgroundPlayer.volume = output
    }

    private fun cancelAmbientTransition() {
        ambientEnvelope?.cancel()
        ambientExit?.cancel()
        pausingAmbient = false
    }

    private fun startAmbientEnvelope(startGain: Float = 0f) {
        ambientEnvelope?.cancel()
        var previous = backgroundPlayer.currentPosition.coerceAtLeast(0L)
        var origin = previous - (startGain * ambientDuration()).toLong()
        setAmbientGain(if (isAmbientFadeEnabled()) startGain else 1f)
        ambientEnvelope = scope.launch {
            while (backgroundPlayer.playWhenReady && backgroundPlayer.playbackState != Player.STATE_ENDED) {
                if (!backgroundPlayer.isPlaying) {
                    delay(40)
                    continue
                }
                val position = backgroundPlayer.currentPosition
                val duration = backgroundPlayer.duration
                if (position < previous) origin = 0L
                previous = position
                val fade = ambientDuration()
                val enabled = isAmbientFadeEnabled()
                setAmbientGain(if (enabled) PlaybackFade.ambientGain(position, duration, position - origin, fade) else 1f)
                val nearEdge = position - origin < fade || (duration > 0 && duration - position <= fade + 150)
                delay(if (enabled && nearEdge) 16L else 100L)
            }
        }
    }

    private suspend fun ramp(start: Float, end: Float, ms: Long, applyGain: (Float) -> Unit) {
        val startTime = SystemClock.elapsedRealtime()
        while (true) {
            val elapsed = SystemClock.elapsedRealtime() - startTime
            applyGain(PlaybackFade.interpolate(start, end, elapsed, ms))
            if (elapsed >= ms) return
            delay(minOf(16L, ms - elapsed))
        }
    }

    private fun finishAmbient(pausing: Boolean, finish: () -> Unit) {
        cancelAmbientTransition()
        if (!backgroundPlayer.isPlaying || !isAmbientFadeEnabled()) {
            finish()
            return
        }
        pausingAmbient = pausing
        val remaining = backgroundPlayer.duration - backgroundPlayer.currentPosition
        val ms = ambientDuration().toLong()
        ambientExit = scope.launch {
            ramp(ambientGain, 0f, if (remaining > 0) minOf(ms, remaining) else ms, ::setAmbientGain)
            pausingAmbient = false
            finish()
        }
    }

    fun handleEvent(event: PlayerEvent) {
        if (event is PlayerEvent.Play || event is PlayerEvent.PlayRadio || event == PlayerEvent.Resume ||
            event == PlayerEvent.Next || event == PlayerEvent.Previous) books.relinquish()
        when (event) {
            is PlayerEvent.Play -> play(event.audio, event.playlist, event.index)
            is PlayerEvent.PlayRadio -> playRadio(event.audio, event.playlist)
            PlayerEvent.Pause -> { pendingTrack?.cancel(); pauseWithVolumeFade() }
            PlayerEvent.Resume -> {
                // 修复：歌曲自然播完后（STATE_ENDED）直接 play() 是空操作。
                // 先 seek 回开头，播放器才回到 READY 状态可再次播放。
                if (mainPlayer.playbackState == Player.STATE_ENDED) {
                    mainPlayer.seekTo(0)
                }
                audioFocusManager.requestFocus()
                playWithVolumeFade()
            }
            PlayerEvent.Next -> skipToNext()
            PlayerEvent.Previous -> skipToPrevious()
            is PlayerEvent.SeekTo -> mainPlayer.seekTo(event.positionMs)
            is PlayerEvent.SetLoopMode -> {
                _state.update { it.copy(loopMode = event.mode) }
                savePlaylistState()
                saveLoopMode()
            }
            PlayerEvent.ToggleBackground -> toggleBackground()
            is PlayerEvent.SetBackgroundAudio -> setBackgroundAudio(event.filePath)
            is PlayerEvent.SetAmbientLoop -> setAmbientLoop(event.enabled)
            is PlayerEvent.SetCrossfade -> _state.update { it.copy(crossfadeDurationMs = event.durationMs) }
            is PlayerEvent.FadeOut -> fadeOut(event.durationMs)
            is PlayerEvent.FadeIn -> fadeIn(event.durationMs)
        }
    }

    private var crossfadeJob: Job? = null
    private var fadeJob: Job? = null

    // 结尾淡出模式：歌曲结尾时淡出并停止
    private var pendingFadeOutAtEnd: Boolean = false
    private var fadeOutDurationMs: Long = 5000L

    // 切片 (A-B 循环) 状态
    private var sliceStartMs: Long = -1L
    private var sliceEndMs: Long = -1L

    /** 设置播放速度（保留当前音调） */
    internal val mediaSpeed: Float get() = mainPlayer.playbackParameters.speed

    fun setPlaybackSpeed(speed: Float) {
        val p = mainPlayer.playbackParameters
        val pitch = p?.pitch ?: 1f
        mainPlayer.playbackParameters = androidx.media3.common.PlaybackParameters(speed, pitch)
    }

    /** 设置音调（保留当前速度） */
    fun setPlaybackPitch(pitch: Float) {
        val p = mainPlayer.playbackParameters
        val speed = p?.speed ?: 1f
        mainPlayer.playbackParameters = androidx.media3.common.PlaybackParameters(speed, pitch)
    }

    /** 设置切片范围（A-B 循环），start/end 为 -1 表示清除 */
    fun setSlice(startMs: Long, endMs: Long) {
        sliceStartMs = startMs
        sliceEndMs = endMs
        if (startMs >= 0) mainPlayer.seekTo(startMs)
    }

    fun clearSlice() {
        sliceStartMs = -1L
        sliceEndMs = -1L
    }

    /** Returns the audio session ID for attaching audio effects. */
    fun getAudioSessionId(): Int = mainPlayer.audioSessionId

    private var volumeFadeJob: Job? = null
    private val pausePending = MutableStateFlow(false)
    val pausingMain get() = pausePending.value
    // Keep the audio clock running through a fade, but acknowledge the tap immediately.
    val displayState = kotlinx.coroutines.flow.combine(state, pausePending) { actual, pending ->
        if (pending && actual.isPlaying) actual.copy(isPlaying = false) else actual
    }

    // The queue already points at the incoming song while the previous one fades out.
    private var incoming: MediaItem? = null

    private fun cancelMainTransition(replacing: Boolean = false) {
        volumeFadeJob?.cancel()
        fadeJob?.cancel()
        crossfadeJob?.cancel()
        val selected = incoming
        incoming = null
        if (!replacing && selected != null) {
            mainPlayer.setMediaItem(selected)
            mainPlayer.prepare()
        }
        pausePending.value = false
        pendingFadeOutAtEnd = false
    }

    private fun playWithVolumeFade() {
        val from = if (mainPlayer.isPlaying) output else 0f
        cancelMainTransition()
        val ms = getVolumeFadeMs()
        output = if (ms > 0) from else focusGain
        mainPlayer.play()
        if (ms > 0) volumeFadeJob = scope.launch {
            ramp(from / focusGain, 1f, ms.toLong()) { output = it * focusGain }
        }
    }

    internal fun pauseForPlan() {
        cancelMainTransition()
        completePause()
    }

    private fun completePause() {
        mainPlayer.pause()
        pausePending.value = false
        output = focusGain
        if (!mixer.active.value && (!backgroundPlayer.playWhenReady || backgroundPlayer.playbackState == Player.STATE_ENDED)) {
            audioFocusManager.abandonFocus()
        }
    }

    private fun pauseWithVolumeFade() {
        if (pausingMain) return
        val ms = settingsPrefs.getInt("pause_fade_ms", getVolumeFadeMs()).coerceIn(0, 3000)
        if (ms == 0 || !mainPlayer.isPlaying) {
            cancelMainTransition()
            completePause()
            return
        }
        startPauseRamp(ms.toLong())
    }

    private fun startPauseRamp(durationMs: Long) {
        cancelMainTransition()
        pausePending.value = true
        val gain = (output / focusGain).coerceIn(0f, 1f)
        volumeFadeJob = scope.launch {
            ramp(gain, 0f, durationMs) { output = it * focusGain }
            completePause()
        }
    }

    // Keep the user's queue. A late resolution must never take over a new playback session.
    internal suspend fun alignParty(songId: String, explicit: Boolean, target: () -> Long): Boolean {
        val before = state.value
        if (!explicit && !before.isPlaying) return false
        fun Audio.matches() = sourceId == "netease" && (sourceSongId ?: id.toString()) == songId
        if (before.currentAudio?.matches() == true) {
            val position = target()
            if (explicit || kotlin.math.abs(mainPlayer.currentPosition - position) > 1500L)
                mainPlayer.seekTo(position)
            if (explicit && !before.isPlaying) handleEvent(PlayerEvent.Resume)
            return true
        }
        val index = before.playlist.indexOfFirst { it.matches() }
        if (index < 0) return false
        val resolved = resolveRemoteUrlOrNull(before.playlist[index]) ?: return false
        if (!kotlinx.coroutines.currentCoroutineContext().isActive ||
            state.value.currentAudio != before.currentAudio || state.value.playlist !== before.playlist ||
            (before.isPlaying && !state.value.isPlaying) || pendingTrack?.isActive == true) return false
        books.relinquish()
        resetRadio(false)
        playResolved(resolved, before.playlist, index, target())
        return true
    }

    private fun play(audio: Audio, playlist: List<Audio>, index: Int) {
        resetRadio(false)
        playInternal(audio, playlist, index)
    }

    /** 电台（私人FM）起播：标记为电台队列，播到末尾自动找新歌续播。 */
    private fun playRadio(audio: Audio, playlist: List<Audio>) {
        resetRadio(true)
        playInternal(audio, playlist)
    }

    /** 底层起播：不改变「是否电台队列」标记，供切歌/上一首内部导航复用（保持电台模式）。 */
    private fun playInternal(audio: Audio, playlist: List<Audio>, requestedIndex: Int = -1, direction: Int = 0) {
        pendingTrack?.cancel()
        val navigatingRadio = isRadioQueue && playlist === currentPlaylist
        val index = locateTrack(playlist, audio, requestedIndex)
        if (!audio.isRemoteSong() || audio.filePath.isNotBlank()) {
            playResolved(audio, playlist, index)
            return
        }
        pendingTrack = scope.launch {
            var position = index
            var candidate = audio
            // A missing track should not block sequential playback. Bound retries on network failure.
            for (attempt in 0 until minOf(playlist.size.coerceAtLeast(1), 5)) {
                val resolved = resolveRemoteUrlOrNull(candidate)
                if (!kotlinx.coroutines.currentCoroutineContext().isActive) return@launch
                if (resolved != null) {
                    playResolved(resolved, if (navigatingRadio) currentPlaylist else playlist, position)
                    return@launch
                }
                if (candidate.sourceId == "bilibili" || direction == 0 || position < 0) break
                position = (position + direction + playlist.size) % playlist.size
                if (position == currentIndex) break
                candidate = playlist[position]
            }
            if (mainPlayer.isPlaying) {
                android.widget.Toast.makeText(context, if (candidate.sourceId == "bilibili")
                    R.string.bili_hint else R.string.play_error_unplayable, android.widget.Toast.LENGTH_SHORT).show()
            } else showUnplayableToast(candidate.sourceId == "bilibili")
        }
    }

    /** 电台队列接近末尾时拉新一批歌追加，保证能一直找歌播放。 */
    private fun maybeRefillRadio() {
        if (!isRadioQueue || radioRefill?.isActive == true) return
        val refiller = radioRefiller ?: return
        // 当前曲目之后还剩 0 或 1 首时提前补齐（留出网络拉取的时间余量）
        val remaining = currentPlaylist.size - currentIndex - 1
        if (remaining > 1) return
        val origin = currentPlaylist
        radioRefill = scope.launch {
            val batch = try {
                refiller()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                return@launch
            }
            if (!isActive || !isRadioQueue || currentPlaylist !== origin) return@launch
            val updated = mergeRadioBatch(origin, batch)
            if (updated === origin) return@launch
            currentPlaylist = updated
            _state.update { it.copy(playlist = updated) }
            savePlaylistState()
        }
    }

    private fun playResolved(audio: Audio, playlist: List<Audio>, matchedIndex: Int, partyStart: Long? = null) {
        if (audio.filePath != state.value.currentAudio?.filePath) clearSlice()
        remoteRetryCount = 0
        cancelMainTransition(replacing = true)
        // Reset volume in case a previous crossfade was cancelled mid-fade,
        // leaving the volume at a partial value.
        output = focusGain
        // 队列变化（用户重新起播，而非随机/顺序切歌）时清空随机历史栈，
        // 避免残留的旧索引在新队列里跳到错误的曲目。
        if (playlist !== currentPlaylist) {
            shuffleHistory.clear()
        }
        currentPlaylist = playlist.ifEmpty { listOf(audio) }
        if (matchedIndex < 0) {
            // 音频不在传入队列中：退化为单曲队列，避免定位到错误的曲目。
            currentPlaylist = listOf(audio)
            currentIndex = 0
        } else {
            currentIndex = matchedIndex
        }

        val crossfadeMs = _state.value.crossfadeDurationMs
        if (partyStart == null && crossfadeMs > 0 && mainPlayer.isPlaying) {
            // Fade out current, then switch
            incoming = MediaItem.fromUri(audio.filePath)
            crossfadeJob = scope.launch {
                val steps = 10
                val stepMs = crossfadeMs / steps
                for (i in steps downTo 1) {
                    output = focusGain * i.toFloat() / steps
                    delay(stepMs.toLong())
                }
                val selected = incoming ?: return@launch
                incoming = null
                output = 0f
                mainPlayer.setMediaItem(selected)
                mainPlayer.prepare()
                mainPlayer.play()
                for (i in 1..steps) {
                    output = focusGain * i.toFloat() / steps
                    delay(stepMs.toLong())
                }
                output = focusGain
            }
        } else {
            val mediaItem = MediaItem.fromUri(audio.filePath)
            mainPlayer.setMediaItem(mediaItem, partyStart ?: 0L)
            mainPlayer.prepare()
            mainPlayer.play()
        }
        _state.update {
            it.copy(currentAudio = audio, playlist = currentPlaylist, playlistIndex = currentIndex)
        }
        saveLastPlayback(audio) // survive process death
        savePlaylistState()     // 持久化完整队列 + 索引 + 循环模式
        // 电台每起播一首都检查一次是否要补齐，保证始终有足够缓冲、不会播到队尾断流。
        if (isRadioQueue) maybeRefillRadio()
        // Record playback history (fire-and-forget)
        scope.launch(Dispatchers.IO) {
            try {
                playHistoryRepository.insert(
                    com.asmrhelper.data.local.db.entity.PlayHistoryEntity(
                        audioTitle = audio.title,
                        audioArtist = audio.artist,
                        filePath = audio.historyPath(),
                        durationMs = audio.durationMs,
                        album = audio.album,
                        playedAt = System.currentTimeMillis()
                    )
                )
            } catch (_: Exception) { /* best-effort */ }
        }
        startMediaServiceIfNeeded()
        audioFocusManager.requestFocus()
    }

    /** Always start the foreground service during playback.
     *  Android requires a foreground-service notification — that's non-negotiable
     *  for background execution. The user's "show_notification" preference only
     *  controls how visible the notification is (lock screen, priority), not
     *  whether the service itself runs. Skipping the service when notifications
     *  are "disabled" would guarantee the app gets killed by OEMs. */
    private fun startMediaServiceIfNeeded() {
        try {
            val intent = Intent(context, AsmrMediaService::class.java)
            ContextCompat.startForegroundService(context, intent)
        } catch (_: Exception) {
            // Android 12+ 后台启动前台服务受限：若解析在线流地址耗时较长、
            // 用户此时已退到后台，startForegroundService 会抛
            // ForegroundServiceStartNotAllowedException。播放由用户在前台触发，
            // 这里吞掉异常避免崩溃，前台音频仍可正常播放。
        }
    }

    private fun skipToNext() {
        if (currentPlaylist.isEmpty() || currentIndex < 0) return
        // 电台：顺序前进，接近末尾自动补齐（私人FM 应能一直找歌，而非循环固定几首）
        if (isRadioQueue) {
            maybeRefillRadio()
            if (currentIndex < currentPlaylist.size - 1) {
                playInternal(currentPlaylist[currentIndex + 1], currentPlaylist)
            } else {
                // 已到末尾且暂无新歌（补齐中/断网）：回到本曲开头继续，避免中断
                mainPlayer.seekTo(0)
                mainPlayer.play()
            }
            return
        }
        val nextIndex = when (_state.value.loopMode) {
            LoopMode.SHUFFLE -> {
                // 记录当前索引，供「上一首」回退到真正听过的那首
                shuffleHistory.addLast(currentIndex)
                // Random track, avoid repeating the same one when possible
                if (currentPlaylist.size <= 1) 0
                else {
                    var idx = (currentPlaylist.indices).random()
                    while (idx == currentIndex) idx = currentPlaylist.indices.random()
                    idx
                }
            }
            else -> {
                val idx = (currentIndex + 1) % currentPlaylist.size
                if (idx == 0 && _state.value.loopMode != LoopMode.LIST) return
                idx
            }
        }
        playInternal(currentPlaylist[nextIndex], currentPlaylist, nextIndex, if (_state.value.loopMode == LoopMode.LIST) 1 else 0)
    }

    private fun skipToPrevious() {
        if (currentPlaylist.isEmpty() || currentIndex < 0) return
        // 随机模式下「上一首」应回到上一次随机切歌前的曲目，而非回到本曲开头。
        // （电台队列始终顺序前进，不适用随机历史栈）
        if (_state.value.loopMode == LoopMode.SHUFFLE && !isRadioQueue) {
            val prev = shuffleHistory.removeLastOrNull()
            if (prev != null && prev in currentPlaylist.indices) {
                playInternal(currentPlaylist[prev], currentPlaylist)
            } else {
                mainPlayer.seekTo(0)
            }
            return
        }
        // 超过 3 秒：回到本曲开头；否则跳到上一首，但在第一首时不再回绕到最后。
        if (mainPlayer.currentPosition > 3000L || currentIndex == 0) {
            mainPlayer.seekTo(0)
            return
        }
        playInternal(currentPlaylist[currentIndex - 1], currentPlaylist, currentIndex - 1, -1)
    }

    private fun handlePlaybackEnded() {
        if (sliceStartMs >= 0L && sliceEndMs > sliceStartMs && !pausingMain) {
            mainPlayer.seekTo(sliceStartMs)
            mainPlayer.play()
            return
        }
        if (pausingMain) {
            cancelMainTransition()
            completePause()
            return
        }
        // 电台无终点：单曲循环除外，其余情况顺序续播并自动找新歌
        if (isRadioQueue) {
            if (_state.value.loopMode == LoopMode.SINGLE) {
                mainPlayer.seekTo(0)
                mainPlayer.play()
            } else {
                skipToNext()
            }
            return
        }
        when (_state.value.loopMode) {
            LoopMode.SINGLE -> {
                mainPlayer.seekTo(0)
                mainPlayer.play()
            }
            LoopMode.LIST, LoopMode.SHUFFLE -> skipToNext()
            LoopMode.NONE -> {
                // 复位到开头并暂停，使播放器回到可再次播放的状态
                mainPlayer.seekTo(0)
                mainPlayer.pause()
                _state.update { it.copy(isPlaying = false) }
            }
        }
    }

    private fun toggleBackground() {
        mixer.stop(true)
        if (pausingAmbient) {
            val gain = ambientGain
            cancelAmbientTransition()
            startAmbientEnvelope(gain)
        } else if (backgroundPlayer.playWhenReady && backgroundPlayer.playbackState != Player.STATE_ENDED) {
            finishAmbient(pausing = true) { backgroundPlayer.pause() }
        } else if (backgroundPlayer.mediaItemCount > 0) {
            resumeAmbient()
        }
    }

    private fun resumeAmbient() {
        cancelAmbientTransition()
        audioFocusManager.requestFocus()
        if (backgroundPlayer.playbackState == Player.STATE_ENDED) backgroundPlayer.seekTo(0)
        if (backgroundPlayer.playbackState == Player.STATE_IDLE) backgroundPlayer.prepare()
        startAmbientEnvelope()
        backgroundPlayer.play()
    }

    fun setBackgroundAudio(filePath: String) {
        mixer.stop(true)
        if (filePath == ambientPath && backgroundPlayer.mediaItemCount > 0) {
            if (backgroundPlayer.isPlaying) {
                val gain = ambientGain
                cancelAmbientTransition()
                startAmbientEnvelope(gain)
            } else resumeAmbient()
            return
        }
        finishAmbient(pausing = false) {
            ambientPath = filePath
            backgroundPlayer.pause()
            backgroundPlayer.setMediaItem(MediaItem.fromUri(filePath))
            backgroundPlayer.prepare()
            audioFocusManager.requestFocus()
            startAmbientEnvelope()
            backgroundPlayer.play()
        }
    }

    fun setAmbientLoop(enabled: Boolean) {
        backgroundPlayer.repeatMode = if (enabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        _state.update { it.copy(ambientLoopEnabled = enabled) }
    }

    fun stopBackground() {
        finishAmbient(pausing = true) {
            backgroundPlayer.pause()
            backgroundPlayer.stop()
            _state.update { it.copy(isBackgroundPlaying = false) }
        }
    }

    private fun fadeOut(durationMs: Long) {
        if (getFadeOutMode() == 1) {
            fadeOutDurationMs = durationMs
            pendingFadeOutAtEnd = true
        } else {
            startPauseRamp(durationMs)
        }
    }

    private fun fadeIn(durationMs: Long) {
        cancelMainTransition()
        val startVol = output
        fadeJob = scope.launch {
            val steps = 20
            val stepMs = durationMs / steps
            mainPlayer.play()
            for (i in 0..steps) {
                output = (startVol + (1f - startVol) * i.toFloat() / steps).coerceAtMost(1f)
                delay(stepMs)
            }
            output = focusGain
            _state.update { it.copy(isPlaying = true) }
        }
    }

    /** 停止播放并释放背景音轨（但不释放 ExoPlayer 实例） */
    fun stop() {
        radioRefill?.cancel()
        books.relinquish()
        pendingTrack?.cancel()
        resumeLayers = false
        mixer.stop(true)
        resumeMainOnFocus = false
        resumeBackgroundOnFocus = false
        pausedByDeviceDisconnect = false
        cancelMainTransition()
        cancelAmbientTransition()
        mainPlayer.pause()
        output = focusGain
        backgroundPlayer.pause()
        backgroundPlayer.stop()
        _state.update { it.copy(isPlaying = false, isBackgroundPlaying = false) }
        audioFocusManager.abandonFocus()
    }

    /** 彻底停止：停止播放、释放音频焦点、关闭前台服务与通知栏。
     *  不释放 ExoPlayer 实例，也不清除记忆播放，之后仍可按播放键续播。 */
    fun stopPlaybackAndService() {
        stop()
        try {
            context.stopService(Intent(context, AsmrMediaService::class.java))
        } catch (_: Exception) { }
    }

    fun release() {
        mixer.stop(true)
        scope.cancel()
        audioDeviceMonitor.stop()
        mainPlayer.release()
        backgroundPlayer.release()
    }
}

/** Signed stream URLs expire. Platform + song ID also works for non-numeric IDs. */
internal fun locateTrack(queue: List<Audio>, track: Audio, requested: Int = -1): Int {
    val remote = track.isRemoteSong()
    fun matches(item: Audio) = if (remote) {
        item.sourceId == track.sourceId &&
            (item.sourceSongId ?: item.id.toString()) == (track.sourceSongId ?: track.id.toString())
    } else !item.isRemoteSong() && track.filePath.isNotBlank() && item.filePath == track.filePath
    if (requested in queue.indices && matches(queue[requested])) return requested
    val exact = queue.indexOfFirst { it === track }
    if (exact >= 0) return exact
    val stable = queue.indexOfFirst(::matches)
    if (stable >= 0 || remote || track.id == 0L) return stable
    return queue.indexOfFirst { !it.isRemoteSong() && it.id == track.id }
}

internal fun mergeRadioBatch(queue: List<Audio>, batch: List<Audio>): List<Audio> {
    if (batch.isEmpty()) return queue
    fun key(track: Audio) = track.sourceId to (track.sourceSongId?.takeIf { it.isNotBlank() }
        ?: track.filePath.ifBlank { track.id.toString() })
    val seen = queue.mapTo(HashSet(), ::key)
    val fresh = batch.filter { seen.add(key(it)) }
    return if (fresh.isEmpty()) queue else queue + fresh
}

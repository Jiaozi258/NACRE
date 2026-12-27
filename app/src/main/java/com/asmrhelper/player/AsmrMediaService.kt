package com.asmrhelper.player

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.media.session.MediaButtonReceiver
import coil.Coil
import coil.request.ImageRequest
import com.asmrhelper.MainActivity
import com.asmrhelper.R
import com.asmrhelper.domain.model.Audio
import com.asmrhelper.domain.model.LoopMode
import com.asmrhelper.domain.model.PlayerState
import com.asmrhelper.util.Constants
import com.asmrhelper.widget.AsmrWidgetProvider
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AsmrMediaService : Service() {

    @Inject lateinit var playerManager: PlayerManager
    private lateinit var mediaSession: MediaSessionCompat
    private var channelReady = false

    // ── 封面异步加载（通知栏 / 锁屏专辑封面）─────────────
    private val coverScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var coverJob: kotlinx.coroutines.Job? = null
    private val prefs by lazy { getSharedPreferences("asmr_settings", MODE_PRIVATE) }
    private val visibilityChanged = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "show_on_lockscreen") refreshNotificationAndSession()
    }
    private var lastState: PlayerState? = null
    private var artworkKey: String? = null
    private var coverBitmap: Bitmap? = null

    // ── WakeLock: prevent CPU sleep during playback ──────
    private var wakeLock: PowerManager.WakeLock? = null

    // ── Notification throttle: avoid rebuild spam ────────
    private var lastNotifTitle: String? = null
    private var lastNotifArtist: String? = null
    private var lastNotifPlaying: Boolean? = null
    private var lastLoop: LoopMode? = null
    private var lastBook = false
    private val timing = SessionTiming()

    // ── MediaSession throttle: avoid setPlaybackState/setMetadata spam ──
    private var lastSessionPlaying: Boolean? = null
    private var lastSessionTitle: String? = null
    private var lastSessionArtist: String? = null
    private var lastSessionDuration: Long = -1L
    private var lastSessionAlbum: String? = null
    private var lastSessionBook = false

    // ── Widget throttle: only notify on actual state changes ──
    private var lastWidgetPlaying: Boolean? = null
    private var lastWidgetTitle: String? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val ch = nm.getNotificationChannel(Constants.NOTIFICATION_CHANNEL_ID)
        channelReady = ch != null
        android.util.Log.i("AsmrMedia", "onCreate channelReady=$channelReady importance=${ch?.importance}")

        // WakeLock: keep CPU on for uninterrupted playback
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "ASMRHelper:PlaybackWakeLock"
        )

        setupMediaSession()
        prefs.registerOnSharedPreferenceChangeListener(visibilityChanged)
        playerManager.setStateListener { state ->
            lastState = state
            WallpaperTrack.post(state)
            val changed = maybeRefreshArtwork(state.currentAudio)
            updateNotification(state,changed)
            updateMediaSessionState(state,changed)
            manageWakeLock(state.isPlaying || state.isBackgroundPlaying)
            // Notify widget only on actual play/pause or title changes (not
            // on every 200ms progress tick — avoids excessive broadcasts).
            val currentTitle = state.currentAudio?.title ?: getString(R.string.app_name)
            if (state.isPlaying != lastWidgetPlaying || currentTitle != lastWidgetTitle) {
                lastWidgetPlaying = state.isPlaying
                lastWidgetTitle = currentTitle
                AsmrWidgetProvider.notifyStateChanged(
                    this, state.isPlaying, currentTitle
                )
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // 通知栏"关闭"按钮 → 彻底停止（停止播放 + 关闭前台服务与通知）
        if (intent?.action == Constants.ACTION_STOP_SERVICE) {
            stopAndDestroy()
            return START_NOT_STICKY
        }

        // Always start the foreground service. Android requires a notification
        // for ALL foreground services — there's no way to run without one.
        // The user's "show_notification" pref only controls lock-screen
        // visibility, not whether the service runs.
        val books = playerManager.books
        if (intent?.action?.startsWith("nacre.book.") == true) {
            if (books.session.value == null) return START_NOT_STICKY
            when (intent.action) {
                "nacre.book.play" -> books.play()
                "nacre.book.pause" -> books.pause()
                "nacre.book.forward" -> books.skip(15000)
                "nacre.book.back" -> books.skip(-15000)
            }
        }
        MediaButtonReceiver.handleIntent(mediaSession, intent)
        val state = playerManager.mediaState()
        lastState = state
        WallpaperTrack.post(state)
        maybeRefreshArtwork(state.currentAudio)
        val notification = buildNotification(state)

        updateMediaSessionState(state, force = true)
        manageWakeLock(state.isPlaying || state.isBackgroundPlaying)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                startForeground(
                    Constants.NOTIFICATION_ID, notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(Constants.NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            android.util.Log.e("AsmrMedia", "startForeground failed: ${e.message}", e)
            stopSelf()
            return START_NOT_STICKY
        }

        // ── Process-death recovery: resume playback if the service was
        //     recreated by START_STICKY after being killed by the OS. ──
        // 仅在进程被杀前处于"播放中"才续播；若用户本已暂停，不应自动出声。
        if (intent == null && playerManager.shouldResumeAfterProcessDeath()) {
            android.util.Log.i("AsmrMedia", "Restarting from process death — resuming playback")
            playerManager.resumeLastPlayback()
        }

        return START_STICKY
    }

    /**
     * Called when the user swipes the app away from the recent-tasks list.
     *
     * The DEFAULT implementation stops the service on many Chinese ROMs
     * (MIUI, ColorOS, OriginOS) even with stopWithTask="false" — they
     * override the AOSP behaviour. Overriding this as a no-op tells the
     * system "keep the service running — the user wants background playback."
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        // 「从最近任务清除时结束进程」：开启后主动停止服务并结束进程；
        // 关闭则保持现状（后台播放不中断，不主动终止）。
        val killOnTaskRemoved = getSharedPreferences("asmr_settings", MODE_PRIVATE)
            .getBoolean("kill_on_task_removed", false)
        if (killOnTaskRemoved) {
            android.util.Log.i("AsmrMedia", "Task removed — killing process per setting")
            stopAndDestroy()
            android.os.Process.killProcess(android.os.Process.myPid())
        } else {
            // Intentionally do NOT call stopSelf() or super.onTaskRemoved()
            android.util.Log.i("AsmrMedia", "Task removed — service staying alive for playback")
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /** 彻底停止：停止播放、移除前台通知、关闭服务。 */
    private fun stopAndDestroy() {
        playerManager.stop()
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) { }
        stopSelf()
    }

    override fun onDestroy() {
        playerManager.books.relinquish()
        releaseWakeLock()
        prefs.unregisterOnSharedPreferenceChangeListener(visibilityChanged)
        coverScope.cancel()
        mediaSession.isActive = false
        mediaSession.release()
        playerManager.setStateListener(null)
        WallpaperTrack.post(null)
        super.onDestroy()
    }

    // ── WakeLock ──────────────────────────────────────────

    private fun manageWakeLock(isPlaying: Boolean) {
        if (isPlaying) {
            if (wakeLock?.isHeld != true) {
                wakeLock?.acquire(24 * 60 * 60 * 1000L) // max timeout
            }
        } else {
            releaseWakeLock()
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) { }
    }

    // ── Notification ──────────────────────────────────────

    /** Build the full MediaStyle notification — called only when content
     *  actually changes, NOT every 200ms progress tick. */
    private fun bookButton(action: String) = PendingIntent.getService(this, 0,
        Intent(this, AsmrMediaService::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE)

    private fun buildNotification(state: PlayerState): android.app.Notification {
        val book = state.currentAudio?.sourceId == "xima"
        val showOnLockScreen = prefs.getBoolean("show_on_lockscreen", false)
        val loopLabel = when (state.loopMode) {
            LoopMode.NONE -> ""
            LoopMode.SINGLE -> " | " + getString(R.string.settings_loop_single)
            LoopMode.LIST -> " | " + getString(R.string.settings_loop_list)
            LoopMode.SHUFFLE -> " | " + getString(R.string.settings_loop_shuffle)
            else -> ""
        }
        val title = state.currentAudio?.title ?: getString(R.string.app_name)
        val subtitle = (state.currentAudio?.artist ?: getString(R.string.play_not_playing)) + loopLabel

        val builder = NotificationCompat.Builder(this, Constants.NOTIFICATION_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSmallIcon(com.asmrhelper.R.drawable.ic_notification)
            .setLargeIcon(coverBitmap.takeUnless { book })
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(android.app.Notification.CATEGORY_TRANSPORT)
            .setOnlyAlertOnce(true)           // no sound/vibration on updates
            .setContentIntent(
                PendingIntent.getActivity(
                    this, if (book) 71 else 0, Intent(this, MainActivity::class.java).apply {
                        if (book) {
                            action = "nacre.open.book"
                            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                    },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .apply {
                if (book) addAction(android.R.drawable.ic_media_rew, "−15 s", bookButton("nacre.book.back"))
            }
            .addAction(
                if (state.isPlaying) android.R.drawable.ic_media_pause
                else android.R.drawable.ic_media_play,
                if (state.isPlaying) getString(R.string.play_pause) else getString(R.string.play_play),
                if (book) bookButton(if (state.isPlaying) "nacre.book.pause" else "nacre.book.play")
                else MediaButtonReceiver.buildMediaButtonPendingIntent(
                    this,
                    if (state.isPlaying) PlaybackStateCompat.ACTION_PAUSE
                    else PlaybackStateCompat.ACTION_PLAY
                )
            )
            .addAction(
                if (book) android.R.drawable.ic_media_ff else android.R.drawable.ic_media_next,
                if (book) "+15 s" else getString(R.string.play_next),
                if (book) bookButton("nacre.book.forward") else MediaButtonReceiver.buildMediaButtonPendingIntent(
                    this, PlaybackStateCompat.ACTION_SKIP_TO_NEXT
                )
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.common_close),
                PendingIntent.getService(
                    this, 0,
                    Intent(this, AsmrMediaService::class.java).setAction(Constants.ACTION_STOP_SERVICE),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .setOngoing(true)
            .setVisibility(
                if (showOnLockScreen) NotificationCompat.VISIBILITY_PUBLIC
                else NotificationCompat.VISIBILITY_SECRET
            )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        }

        return builder.build()
    }

    /** Smart notification update — only rebuilds when content changes.
     *  The system media session owns progress. */
    private fun updateNotification(state: PlayerState, force: Boolean = false) {
        // Always show a notification — Android requires it for foreground
        // services. The pref only controls lock-screen visibility, not whether
        // the notification exists. Without a notification, startForeground()
        // crashes the service after 5 seconds (ANR).
        val title = state.currentAudio?.title
        val artist = state.currentAudio?.artist
        val isPlaying = state.isPlaying

        // Check if content actually changed (title, artist, play/pause)
        val contentChanged = title != lastNotifTitle
            || artist != lastNotifArtist
            || isPlaying != lastNotifPlaying

        val book = state.currentAudio?.sourceId == "xima"
        if (force || contentChanged || lastLoop != state.loopMode || lastBook != book) {
            try {
                val nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
                nm.notify(Constants.NOTIFICATION_ID, buildNotification(state))
                lastNotifTitle = title
                lastNotifArtist = artist
                lastNotifPlaying = isPlaying
                lastLoop = state.loopMode
                lastBook = book
            } catch (_: Exception) { }
        }
    }

    // ── 封面异步加载 ─────────────────────────────────────
    // 切歌时异步读取封面（在线封面 URL / 本地内嵌图），完成后强制刷新通知与
    // MediaSession 元数据，让下拉状态栏和锁屏显示专辑封面。

    private fun maybeRefreshArtwork(audio: Audio?): Boolean {
        val key = audio?.takeUnless { it.sourceId == "xima" }?.let {
            it.coverUrl?.takeIf(String::isNotBlank) ?: it.filePath.takeUnless { path ->
                path.isBlank() || path.startsWith("http",ignoreCase=true)
            }
        }
        if (key == artworkKey) return false
        coverJob?.cancel()
        artworkKey = key
        coverBitmap = null
        if (key != null && audio != null) coverJob = coverScope.launch {
            val image = kotlinx.coroutines.withContext(Dispatchers.IO) {
                val first = loadCoverBitmap(audio)
                if (first==null && audio.coverUrl?.startsWith("http",ignoreCase=true)==true) {
                    kotlinx.coroutines.delay(2400)
                    loadCoverBitmap(audio)
                } else first
            }
            if (key == artworkKey && image != null) {
                coverBitmap = image
                refreshNotificationAndSession()
            }
        }
        return true
    }

    private suspend fun loadCoverBitmap(audio: Audio): Bitmap? {
        val url = audio.coverUrl
        if (!url.isNullOrBlank()) {
            val result = try {
                val request = ImageRequest.Builder(this).data(url).size(384)
                    .scale(coil.size.Scale.FIT).allowHardware(false).build()
                Coil.imageLoader(this).execute(request).drawable?.toBitmap()
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
              catch (_: Exception) { null }
            if (result != null) {
                val max = maxOf(result.width,result.height)
                if (max <= 384) return result
                return Bitmap.createScaledBitmap(result,(result.width*384/max).coerceAtLeast(1),
                    (result.height*384/max).coerceAtLeast(1),true)
            }
        }
        return runCatching { com.asmrhelper.util.embeddedArtwork(this,audio.filePath,384) }.getOrNull()
    }

    private fun refreshNotificationAndSession() {
        lastState?.let { state ->
            updateNotification(state, force = true)
            updateMediaSessionState(state, force = true)
        }
    }

    // ── MediaSession ──────────────────────────────────────

    private fun setupMediaSession() {
        mediaSession = MediaSessionCompat(this, "ASMRHelper").apply {
            setFlags(
                MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
            )
            setPlaybackState(
                PlaybackStateCompat.Builder()
                    .setActions(
                        PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_STOP
                    ).build()
            )
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() {
                    if (playerManager.books.session.value != null) return playerManager.books.play()
                    android.util.Log.d("AsmrMedia", "Headset: PLAY received")
                    playerManager.handleEvent(PlayerEvent.Resume)
                }
                override fun onPause() {
                    if (playerManager.books.session.value != null) return playerManager.books.pause()
                    android.util.Log.d("AsmrMedia", "Headset: PAUSE received")
                    playerManager.handleEvent(PlayerEvent.Pause)
                }
                override fun onSkipToNext() {
                    if (playerManager.books.session.value != null) return playerManager.books.skip(15000)
                    android.util.Log.d("AsmrMedia", "Headset: SKIP_NEXT received")
                    playerManager.handleEvent(PlayerEvent.Next)
                }
                override fun onSkipToPrevious() {
                    if (playerManager.books.session.value != null) return playerManager.books.skip(-15000)
                    android.util.Log.d("AsmrMedia", "Headset: SKIP_PREV received")
                    playerManager.handleEvent(PlayerEvent.Previous)
                }
                override fun onSeekTo(pos: Long) {
                    if (playerManager.books.session.value != null) playerManager.books.seek(pos)
                }
                override fun onFastForward() { playerManager.books.skip(15000) }
                override fun onRewind() { playerManager.books.skip(-15000) }
                override fun onStop() {
                    // "停止"（蓝牙/耳机/语音助手）应停止播放，而不是只杀服务
                    // 让播放器继续出声（僵尸播放）。playerManager.stop() 会暂停
                    // 主播放器并停止环境音。
                    playerManager.stop()
                }
            })
        }
        mediaSession.isActive = true
    }

    private fun updateMediaSessionState(state: PlayerState, force: Boolean = false) {
        val book = state.currentAudio?.sourceId == "xima"
        val playing = state.isPlaying
        val title = state.currentAudio?.title
        val artist = state.currentAudio?.artist
        val duration = state.durationMs
        val rate = if (!playing) 0f else if (book) playerManager.books.rate else playerManager.mediaSpeed
        val metaChanged = force || title != lastSessionTitle || artist != lastSessionArtist ||
            duration != lastSessionDuration || book != lastSessionBook || state.currentAudio?.album != lastSessionAlbum
        if (!timing.update(android.os.SystemClock.elapsedRealtime(),state.progressMs,rate,
                metaChanged || playing!=lastSessionPlaying)) return

        lastSessionPlaying = playing
        lastSessionTitle = title
        lastSessionArtist = artist
        lastSessionDuration = duration
        lastSessionAlbum = state.currentAudio?.album
        lastSessionBook = book

        mediaSession.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setState(
                    if (playing) PlaybackStateCompat.STATE_PLAYING
                    else PlaybackStateCompat.STATE_PAUSED,
                    state.progressMs, rate
                )
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or PlaybackStateCompat.ACTION_PAUSE or
                    PlaybackStateCompat.ACTION_PLAY_PAUSE or PlaybackStateCompat.ACTION_STOP or
                    (if (book) PlaybackStateCompat.ACTION_SEEK_TO or PlaybackStateCompat.ACTION_REWIND or
                        PlaybackStateCompat.ACTION_FAST_FORWARD
                    else PlaybackStateCompat.ACTION_SKIP_TO_NEXT or PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS)
                ).build()
        )
        if (!metaChanged) return
        val meta = android.support.v4.media.MediaMetadataCompat.Builder()
            .putString(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_ALBUM, state.currentAudio?.album)
            .putString(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_TITLE, title)
            .putString(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
            .putLong(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_DURATION, duration)
        if (!book) coverBitmap?.let { bmp ->
            meta.putBitmap(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_ALBUM_ART, bmp)
        }
        mediaSession.setMetadata(meta.build())
    }
}

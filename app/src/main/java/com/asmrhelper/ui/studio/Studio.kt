package com.asmrhelper.ui.studio

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.*
import com.asmrhelper.data.local.db.AsmrDatabase
import com.asmrhelper.domain.model.*
import com.asmrhelper.domain.repository.SettingsRepository
import com.asmrhelper.player.*
import com.asmrhelper.ui.play.PlayViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

internal enum class Panel { PURE, BACKDROP, LAYOUT, MIX, TIMER, RANDOM, CLIP, NIGHT, DEVICE, BACKUP, BOOKS }
internal val LocalStudio = staticCompositionLocalOf<Studio> { error("Studio not installed") }

internal fun Audio.stableKey() = if (sourceId.isNotBlank() && !sourceSongId.isNullOrBlank())
    "remote:$sourceId:$sourceSongId" else "file:" + filePath.substringAfterLast('/').substringBefore('?') + ":" + durationMs

internal data class Mark(val song: String, val title: String, val label: String, val start: Long,
                         val end: Long, val time: Long = System.currentTimeMillis()) {
    fun json() = JSONArray(listOf(song,title,label,start,end,time))
    companion object {
        fun from(a: JSONArray): Mark = Mark(a.getString(0),a.getString(1),a.getString(2),
            a.getLong(3),a.getLong(4),a.getLong(5)).also {
            require(it.start >= 0 && it.end >= it.start && it.end < Long.MAX_VALUE / 2)
        }
    }
}

internal fun marks(text: String): List<Mark> {
    val data = JSONArray(text)
    return List(data.length()) { Mark.from(data.getJSONArray(it)) }
}

internal fun encodeMarks(marks: List<Mark>) = JSONArray(marks.map { it.json() }).toString()

internal class Studio(
    val context: Context, val vm: PlayViewModel, val player: PlayerManager, val db: AsmrDatabase,
    val settings: SettingsRepository, val scope: CoroutineScope
) {
    val prefs = context.getSharedPreferences("nacre_studio", Context.MODE_PRIVATE)
    var panel by mutableStateOf<Panel?>(null)
    var bookShare by mutableStateOf("")
    var pureHintSeen = false
    var pureMode by mutableStateOf(prefs.getString("pure","follow") ?: "follow")
    var gesture by mutableStateOf(prefs.getBoolean("doubleTap",true))
    var asmrOrder by mutableStateOf(prefs.getString("asmr","").orEmpty())
    var musicOrder by mutableStateOf(prefs.getString("music","").orEmpty())
    var awakePages by mutableIntStateOf(restoreAwake(
        prefs.getInt("awakePages", 0), prefs.getBoolean("awakeIndependent", false)))
        private set

    fun changeAwake(page: AwakePage, on: Boolean) {
        awakePages = page.update(awakePages, on)
        prefs.edit().putInt("awakePages", awakePages).putBoolean("awakeIndependent", true).apply()
    }

    var lyricsEntry by mutableStateOf(prefs.getString("lyricsEntry", "both") ?: "both")
        private set
    var collapseSeconds by mutableIntStateOf(prefs.getInt("collapseSeconds", 3))
        private set

    fun changeLyricsEntry(value: String) {
        lyricsEntry = value
        prefs.edit().putString("lyricsEntry", value).apply()
    }

    fun changeCollapse(seconds: Int) {
        collapseSeconds = seconds
        prefs.edit().putInt("collapseSeconds", seconds).apply()
    }

    var layoutMusic by mutableStateOf(false)
    var revision by mutableIntStateOf(0)
    val mixer get() = player.mixer
    private val initial = SoundPlan(listOf(Layer("builtin:ambient_rain",35),Layer("builtin:ambient_campfire",20)),listOf(
        SoundCue(10,CueAction.AMBIENT,60),SoundCue(20,CueAction.MAIN,60),
        SoundCue(30,CueAction.AMBIENT_ONLY),SoundCue(45,CueAction.STOP,0,60)))
    var plan by mutableStateOf(runCatching { SoundPlan.decode(prefs.getString("draft","")!!) }.getOrDefault(initial))
        private set
    var clips by mutableStateOf(marks(prefs.getString("clips","[]")!!))
    var night by mutableStateOf(marks(prefs.getString("night","[]")!!))
    var running by mutableStateOf(false)
    var elapsedMs by mutableLongStateOf(0L)
    var held by mutableStateOf(false)
    var looping by mutableStateOf<Mark?>(null)
    private var schedule: Job? = null
    private var locating: Job? = null
    private var nightActive = false
    private var primaryGain = 1f
    private var layersOnly = false
    var currentRoute by mutableStateOf("")
    var deviceKey by mutableStateOf("")
    var autoKey = ""
    var beforeDevice: String? = null

    init {
        scope.launch {
            player.state.collect { state ->
                looping?.let { if (state.currentAudio?.stableKey() != it.song) looping = null }
            }
        }
    }

    fun write(key: String, value: String) {
        prefs.edit().putString(key,value).apply()
        revision++
    }
    fun change(value: SoundPlan) {
        val previous = plan.tracks
        plan = value.checked()
        if (mixer.active.value) {
            if (previous.map { it.path } != plan.tracks.map { it.path }) playMix()
            else plan.tracks.forEach(mixer::update)
        }
        write("draft",plan.encode())
    }
    fun playMix() {
        if (plan.tracks.isEmpty()) mixer.stop(true)
        else player.mix(plan.tracks,settings::getBuiltInResId)
    }
    fun startSchedule() {
        stopSchedule()
        vm.cancelTimer()
        playMix()
        layersOnly = player.state.value.currentAudio == null
        if (!layersOnly && !player.state.value.isPlaying) player.handleEvent(PlayerEvent.Resume)
        val cues = plan.cues
        running = true
        elapsedMs = 0
        schedule = scope.launch {
            var last = SystemClock.elapsedRealtime()
            var i = 0
            var fromMain = 1f
            var fromMix = 1f
            var started = false
            while (isActive && i < cues.size) {
                delay(100)
                val now = SystemClock.elapsedRealtime()
                val playing = if (layersOnly) mixer.active.value && !mixer.paused else player.state.value.isPlaying
                if (layersOnly && !mixer.active.value) break
                if (!layersOnly && player.state.value.isPlaying) {
                    if (mixer.paused && held) mixer.resume()
                } else if (!layersOnly && !mixer.paused && mixer.active.value) mixer.pause()
                held = !playing
                elapsedMs += elapsedPlanMs(last,now,playing)
                last = now
                if (!playing) continue
                val cue = cues[i]
                val since = elapsedMs - cue.minute * 60000L
                if (since < 0L) continue
                if (!started) {
                    started = true
                    fromMain = primaryGain
                    fromMix = mixer.master
                }
                val ms = cue.seconds * 1000L
                val value = cue.level / 100f
                when (cue.action) {
                    CueAction.MAIN -> primaryGain = PlaybackFade.interpolate(fromMain,value,since,ms)
                    CueAction.AMBIENT -> mixer.master = PlaybackFade.interpolate(fromMix,value,since,ms)
                    CueAction.AMBIENT_ONLY -> primaryGain = PlaybackFade.interpolate(fromMain,0f,since,ms)
                    CueAction.STOP -> {
                        primaryGain = PlaybackFade.interpolate(fromMain,0f,since,ms)
                        mixer.master = PlaybackFade.interpolate(fromMix,0f,since,ms)
                    }
                }
                player.master(primaryGain)
                if (since >= ms) {
                    if (cue.action == CueAction.AMBIENT_ONLY || cue.action == CueAction.STOP) {
                        player.pauseForPlan()
                        // A later manual resume must not inherit the silent end of this fade.
                        primaryGain = 1f
                        player.master(primaryGain)
                        layersOnly = true
                    }
                    if (cue.action == CueAction.STOP) mixer.stop(true)
                    i++
                    started = false
                }
            }
            running = false
            held = false
            if (!mixer.active.value || cues.lastOrNull()?.action == CueAction.STOP) resetLevels()
        }
    }
    private fun resetLevels() {
        primaryGain = 1f
        player.master(1f)
        mixer.master = 1f
    }
    fun stopSchedule() {
        schedule?.cancel()
        if (mixer.paused && held) mixer.stop(true)
        held = false
        running = false
        elapsedMs = 0L
        resetLevels()
    }

    fun record(kind: String) {
        val state = player.state.value
        val audio = state.currentAudio ?: return
        if (kind == "start") nightActive = true
        if (!nightActive) return
        val entry = Mark(audio.stableKey(),audio.title,kind,state.progressMs,state.progressMs)
        night = listOf(entry) + (if (kind == "start") emptyList() else night.filterNot { it.label == kind })
        write("night",encodeMarks(night))
        if (kind == "end") nightActive = false
    }
    fun cancelNight() { nightActive = false }
    fun saveClips(list: List<Mark>) {
        clips = list
        write("clips",encodeMarks(list))
    }
    fun locate(mark: Mark, loop: Boolean): Boolean {
        val state = player.state.value
        val target = state.currentAudio?.takeIf { it.stableKey() == mark.song }
            ?: (vm.uiState.value.audioList + state.playlist)
                .filter { it.stableKey() == mark.song }
                .distinctBy { it.filePath }
                .singleOrNull() ?: return false
        locating?.cancel()
        locating = scope.launch {
            looping = null
            vm.clearSlice()
            if (state.currentAudio?.stableKey() != mark.song) {
                vm.play(target)
                val found = withTimeoutOrNull(12000) {
                    player.state.first { it.currentAudio?.stableKey() == mark.song && it.isPlaying }
                }
                if (found == null) return@launch
            } else if (!state.isPlaying) player.handleEvent(PlayerEvent.Resume)
            vm.seekTo(mark.start)
            looping = if (loop) mark else null
            if (loop) vm.setSlice(mark.start,mark.end)
        }
        panel = null
        return true
    }
}

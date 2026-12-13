package com.asmrhelper.player

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.SystemClock
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow

/** All MediaPlayer calls and callbacks run on the main looper. */
internal class LayerMixer(private val context: Context, private val scope: CoroutineScope) {
    private class Channel(var layer: Layer, val player: MediaPlayer) {
        var ready = false
        var ramp = 0f
        var job: Job? = null
    }
    private val channels = mutableMapOf<String, Channel>()
    val active = MutableStateFlow(false)
    val failed = MutableStateFlow<Set<String>>(emptySet())
    var paused = false
        private set
    var solo: String? = null
        set(value) { field = value; adjust() }
    var master = 1f
        set(value) { field = value; adjust() }
    var focus = 1f
        set(value) { field = value; adjust() }

    private fun adjust() {
        val sum = channels.values.sumOf { if (solo == null || it.layer.path == solo) it.layer.gain else 0 }
        channels.values.forEach { c ->
            if (c.ready) {
                val mute = solo != null && c.layer.path != solo
                val weight = if (mute) 0f else c.ramp * master * focus * (100f / sum.coerceAtLeast(100))
                val (l,r) = mixLevels(c.layer, weight)
                c.player.setVolume(l, r)
            }
        }
    }

    private fun close(c: Channel) {
        if (channels[c.layer.path] !== c) return
        channels.remove(c.layer.path)
        c.job?.cancel()
        c.player.release()
        active.value = channels.isNotEmpty()
        adjust()
    }

    private fun fade(c: Channel, to: Float) {
        c.job?.cancel()
        val start = c.ramp
        c.job = scope.launch {
            val time = SystemClock.elapsedRealtime()
            do {
                val elapsed = SystemClock.elapsedRealtime() - time
                c.ramp = PlaybackFade.interpolate(start, to, elapsed, c.layer.fade.toLong())
                adjust()
                if (elapsed >= c.layer.fade) break
                delay(20)
            } while (isActive)
            if (to == 0f) close(c)
        }
    }

    fun pause() {
        paused = true
        channels.values.filter { it.ready }.forEach { it.player.pause() }
    }
    fun resume() {
        paused = false
        channels.values.filter { it.ready }.forEach { it.player.start() }
    }

    fun stop(immediate: Boolean = false) {
        channels.values.toList().forEach { if (immediate || paused || !it.ready) close(it) else fade(it, 0f) }
    }

    fun apply(layers: List<Layer>, resource: (String) -> Int) {
        stop(true)
        failed.value = emptySet()
        paused = false
        solo = null
        layers.forEach { layer ->
            val p = MediaPlayer()
            val c = Channel(layer,p)
            channels[layer.path] = c
            fun failure() {
                if (channels[layer.path] !== c) return
                failed.value = failed.value + layer.path
                close(c)
            }
            runCatching {
                p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
                p.setOnErrorListener { _,_,_ -> failure(); true }
                p.setOnCompletionListener { close(c) }
                p.setOnPreparedListener {
                    if (channels[layer.path] === c) {
                        c.ready = true
                        p.isLooping = c.layer.loop
                        adjust()
                        if (!paused) p.start()
                        fade(c, 1f)
                    }
                }
                if (layer.path.startsWith("builtin:")) {
                    context.resources.openRawResourceFd(resource(layer.path)).use {
                        p.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                    }
                } else p.setDataSource(layer.path)
                p.prepareAsync()
            }.onFailure { failure() }
        }
        active.value = channels.isNotEmpty()
    }
    fun update(layer: Layer) {
        val c = channels[layer.path] ?: return
        c.layer = layer
        if (c.ready) c.player.isLooping = layer.loop
        adjust()
    }
}

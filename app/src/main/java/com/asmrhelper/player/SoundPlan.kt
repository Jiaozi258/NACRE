package com.asmrhelper.player

import org.json.JSONArray
import org.json.JSONObject

data class Layer(val path: String, val gain: Int = 25, val pan: Int = 0,
                 val loop: Boolean = true, val fade: Int = 800, val locked: Boolean = false)

enum class CueAction { MAIN, AMBIENT, AMBIENT_ONLY, STOP }
data class SoundCue(val minute: Int, val action: CueAction, val level: Int = 0, val seconds: Int = 5)
data class SoundPlan(val tracks: List<Layer> = emptyList(), val cues: List<SoundCue> = emptyList()) {
    fun checked(): SoundPlan {
        require(tracks.size <= 3 && tracks.map { it.path }.distinct().size == tracks.size)
        require(tracks.all { it.path.isNotBlank() && it.gain in 0..100 && it.pan in -100..100 && it.fade in 0..5000 })
        require(cues.size <= 100 && cues.all { it.minute in 0..1440 && it.level in 0..100 && it.seconds in 0..60 })
        require(cues.zipWithNext().all { (a,b) -> a.minute < b.minute && a.action != CueAction.STOP })
        return this
    }

    fun encode() = JSONObject().put("layers", JSONArray().apply {
        tracks.forEach { put(JSONArray(listOf(it.path, it.gain, it.pan, it.loop, it.fade, it.locked))) }
    }).put("cues", JSONArray().apply {
        cues.forEach { put(JSONArray(listOf(it.minute, it.action.name, it.level, it.seconds))) }
    }).toString()

    companion object {
        fun decode(source: String): SoundPlan {
            val json = JSONObject(source)
            val layers = json.getJSONArray("layers")
            val steps = json.getJSONArray("cues")
            return SoundPlan(List(layers.length()) {
                val l = layers.getJSONArray(it)
                Layer(l.getString(0), l.getInt(1), l.getInt(2), l.getBoolean(3), l.getInt(4), l.getBoolean(5))
            }, List(steps.length()) {
                val s = steps.getJSONArray(it)
                SoundCue(s.getInt(0), CueAction.valueOf(s.getString(1)), s.getInt(2), s.getInt(3))
            }).checked()
        }
    }
}

internal fun mixLevels(track: Layer, weight: Float, pan: Int = track.pan): Pair<Float, Float> {
    val level = (track.gain / 100f * weight).coerceIn(0f, 1f)
    return level * (1 - pan / 100f).coerceIn(0f,1f) to level * (1 + pan / 100f).coerceIn(0f,1f)
}

internal fun elapsedPlanMs(last: Long, now: Long, active: Boolean): Long =
    if (active) (now - last).coerceAtLeast(0L) else 0L

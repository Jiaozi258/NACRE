package com.asmrhelper.ui.theme

import android.content.SharedPreferences
import androidx.compose.runtime.*

@Stable
class PlaybackOptions(private val prefs: SharedPreferences) {
    private val selected = mutableStateMapOf<String,Int>()
    init {
        for ((key, range) in ranges) {
            selected[key] = prefs.getInt(key, defaults[key] ?: 0).coerceIn(range)
        }
    }

    operator fun get(key: String) = selected.getValue(key)
    operator fun set(key: String, index: Int) {
        require(index in ranges.getValue(key))
        selected[key] = index
        prefs.edit().putInt(key, index).apply()
    }

    companion object {
        val ranges = mapOf("pearl_mode" to 0..2, "cover_form" to 0..2, "cover_light" to 0..1, "weave" to 0..2, "mirror" to 0..2,
            "spread" to 0..1, "response" to 0..2, "intensity" to 0..2, "visibility" to 0..2,
            "music_layer" to 0..3, "asmr_layer" to 0..2, "fish_power" to 0..2,
            "viz_color" to 0..2, "disc_seek" to 0..1, "season" to 0..4)
        val defaults = mapOf("pearl_mode" to 1, "weave" to 1, "mirror" to 1, "response" to 1, "intensity" to 2,
            "visibility" to 1, "fish_power" to 1)
    }
}

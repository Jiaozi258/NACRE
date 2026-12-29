package com.asmrhelper.ui.theme

import android.content.SharedPreferences
import androidx.compose.runtime.*

@Immutable
internal data class GlassSettings(
    val light: Int = 120, val blur: Int = 78, val tint: Int = 86, val bend: Int = 140
) {
    fun valid() = GlassSettings(light.coerceIn(0,200), blur.coerceIn(0,200),
        tint.coerceIn(0,200), bend.coerceIn(0,250))

    companion object {
        val presets = listOf(GlassSettings(), GlassSettings(135,32,40,165),
            GlassSettings(82,178,130,50), GlassSettings(175,52,54,226))
    }
}

// Independent of ui_style and of the selected image. Switching presentation never
// overwrites the Android player's background, layout, or font path.
@Stable
internal class GlassPreferences(private val prefs: SharedPreferences) {
    var enabled by mutableStateOf(prefs.getBoolean("ios_enabled",false))
        private set
    var inter by mutableStateOf(prefs.getBoolean("ui_inter",false))
        private set
    var blurBehind by mutableStateOf(prefs.getBoolean("ios_blur",true))
        private set
    var feedback by mutableStateOf(prefs.getBoolean("ios_feedback",true))
        private set
    var motion by mutableStateOf(prefs.getBoolean("ios_motion",true))
        private set
    // Legacy Fluid (2) uses Glow (1) without changing the active custom background.
    var background by mutableIntStateOf(prefs.getInt("ios_background",
        if (ThemeStyle.restore(prefs.getString("ui_style",null),false).illustrated) 0 else 1).coerceIn(0,1))
        private set
    var material by mutableStateOf(GlassSettings(prefs.getInt("glass_light",120),
        prefs.getInt("glass_blur",78),prefs.getInt("glass_tint",86),prefs.getInt("glass_bend",140)).valid())
        private set

    fun enable(value:Boolean) { enabled=value; prefs.edit().putBoolean("ios_enabled",value).apply() }
    fun font(value:Boolean) { inter=value; prefs.edit().putBoolean("ui_inter",value).apply() }
    fun blur(value:Boolean) { blurBehind=value; prefs.edit().putBoolean("ios_blur",value).apply() }
    fun haptics(value:Boolean) { feedback=value; prefs.edit().putBoolean("ios_feedback",value).apply() }
    fun animate(value:Boolean) { motion=value; prefs.edit().putBoolean("ios_motion",value).apply() }
    fun scene(index:Int) {
        background=index.coerceIn(0,1)
        prefs.edit().putInt("ios_background",background).apply()
    }
    fun adjust(value:GlassSettings) { material=value.valid() }
    fun persist() {
        val v=material
        prefs.edit().putInt("glass_light",v.light).putInt("glass_blur",v.blur)
            .putInt("glass_tint",v.tint).putInt("glass_bend",v.bend).apply()
    }
}

internal val Ios: Boolean @Composable @ReadOnlyComposable get() = LocalAppearance.current.glass.enabled
internal val glassPrefs: GlassPreferences @Composable @ReadOnlyComposable get() = LocalAppearance.current.glass

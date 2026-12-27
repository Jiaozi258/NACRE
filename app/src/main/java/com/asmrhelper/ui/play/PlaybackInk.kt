package com.asmrhelper.ui.play

import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import com.asmrhelper.domain.model.PlaybackBackgroundMode
import com.asmrhelper.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Compare contrast against black and white in linear light. Sample only a thumbnail,
// on a worker, leaving the user’s image, blur and per-track binding unchanged.
internal fun useLightInk(luminance: Float) = luminance < .18f

@Composable
internal fun photoIsDark(path: String): Boolean {
    val context = LocalContext.current
    val state = androidx.compose.runtime.remember(path) { androidx.compose.runtime.mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(path) {
        state.value = withContext(Dispatchers.IO) {
            val request = ImageRequest.Builder(context).data(path).size(32, 32).allowHardware(false).build()
            val image = (context.imageLoader.execute(request).drawable as? BitmapDrawable)?.bitmap
                ?: return@withContext true
            var sum = 0f
            for (x in 0 until image.width) for (y in 0 until image.height) {
                sum += Color(image.getPixel(x, y)).luminance()
            }
            useLightInk(sum / (image.width * image.height))
        }
    }
    return state.value
}

internal fun AppColors.forBackdrop(dark: Boolean): AppColors {
    val surfaces = if (useLightInk(surface.luminance()) == dark) this
        else if (dark) DarkAppColors else LightAppColors
    return if (dark) surfaces.copy(textPrimary = Color.White, textSecondary = Color(0xFFF0F5FA), textHint = Color(0xFFE5E9F3))
    else surfaces.copy(textPrimary = Color(0xFF101A23), textSecondary = Color(0xFF17232D), textHint = Color(0xFF26363C))
}

@Composable
internal fun ThemeStyle.selectedPlaybackAccent(dark: Boolean): Color {
    val selection = if (this == ThemeStyle.CLASSIC || LocalAppearance.current.tint >= 0)
        LocalThemeAccent.current else null
    return playbackAccent(dark, selection)
}

internal fun ThemeStyle.playbackAccent(dark: Boolean, chosen: Color? = null): Color {
    if (chosen != null) {
        val ink = if (dark) Color.White else Color.Black
        for (step in 0..10) {
            val color = androidx.compose.ui.graphics.lerp(chosen, ink, step / 10f)
            if (if (dark) color.luminance() >= .55f else color.luminance() <= .18f) return color
        }
        return ink
    }
    return when {
        !dark -> Color(0xFF123653)
        this == ThemeStyle.GLASS -> Color(0xFF91F9E7)
        this == ThemeStyle.FRESH -> Color(0xFFB9E6FF)
        this == ThemeStyle.VAPOR -> Color(0xFFFFC9F0)
        this == ThemeStyle.CLASSIC || this == ThemeStyle.PEARL -> Color(0xFFD1E3FF)
        else -> accent()
    }
}

@Composable
internal fun musicBackdropDark(mode: PlaybackBackgroundMode, path: String?): Boolean = when {
    mode == PlaybackBackgroundMode.CUSTOM_IMAGE && path != null -> photoIsDark(path)
    mode == PlaybackBackgroundMode.SYSTEM_SOLID || mode == PlaybackBackgroundMode.CUSTOM_IMAGE -> isSystemInDarkTheme()
    else -> true
}

/** Adjust lightness along the source RGB ray without synthesizing new hues. */
internal fun flowColors(first: Color, second: Color): Pair<Color, Color> {
    fun tone(c: Color, target: Float): Color {
        val max = maxOf(c.red,c.green,c.blue)
        val full = if (max < .015f) Color.White else Color(c.red/max,c.green/max,c.blue/max)
        val lighten = full.luminance() < target
        var low = 0f
        var high = 1f
        fun shade(x:Float) = if (lighten)
            Color(full.red+(1-full.red)*x,full.green+(1-full.green)*x,full.blue+(1-full.blue)*x)
            else Color(full.red*x,full.green*x,full.blue*x)
        repeat(10) {
            val mid = (low+high)*.5f
            if (shade(mid).luminance() < target) low=mid else high=mid
        }
        return shade(low)
    }
    return if (first.luminance()>second.luminance()) tone(first,.098f) to tone(second,.023f)
        else tone(first,.023f) to tone(second,.098f)
}

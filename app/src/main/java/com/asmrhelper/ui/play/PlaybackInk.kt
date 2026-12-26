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

/** Preserve cover hues when distinct. A monochrome cover needs a second hue.
 *  Bound brightness before compositing, so moving the colors never flashes behind lyrics. */
internal fun flowColors(first: Color, second: Color): Pair<Color, Color> {
    fun hue(c: Color): Float? {
        val hi = maxOf(c.red,c.green,c.blue)
        val span = hi - minOf(c.red,c.green,c.blue)
        if (span < .065f) return null
        val part = when (hi) {
            c.red -> (c.green - c.blue) / span
            c.green -> (c.blue - c.red) / span + 2
            else -> (c.red - c.green) / span + 4
        }
        return (part * 60f + 360f) % 360f
    }
    fun tone(angle: Float, value: Float): Color {
        var color = Color.hsv(angle, .74f, value)
        while (color.luminance() > .105f) {
            color = Color(color.red * .94f, color.green * .94f, color.blue * .94f)
        }
        return color
    }
    val h1 = hue(first) ?: hue(second)?.let { (it + 270f) % 360f }
        ?: if (first.luminance() > .5f) 195f else 249f
    val h2 = hue(second)?.takeIf { kotlin.math.abs(it - h1) in 46f..314f }
        ?: (h1 + 98f) % 360f
    return tone(h1, .58f) to tone(h2, .87f)
}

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

internal fun AppColors.forBackdrop(dark: Boolean) = if (dark)
    copy(textPrimary = Color.White, textSecondary = Color(0xFFF0F5FA), textHint = Color(0xFFE5E9F3))
else copy(textPrimary = Color(0xFF101A23), textSecondary = Color(0xFF17232D), textHint = Color(0xFF26363C))

internal fun ThemeStyle.playbackAccent(dark: Boolean) = when {
    !dark -> Color(0xFF123653)
    this == ThemeStyle.GLASS -> Color(0xFF91F9E7)
    this == ThemeStyle.FRESH -> Color(0xFF9FDAFF)
    else -> accent()
}

@Composable
internal fun musicBackdropDark(mode: PlaybackBackgroundMode, path: String?): Boolean = when {
    mode == PlaybackBackgroundMode.CUSTOM_IMAGE && path != null -> photoIsDark(path)
    mode == PlaybackBackgroundMode.SYSTEM_SOLID || mode == PlaybackBackgroundMode.CUSTOM_IMAGE -> isSystemInDarkTheme()
    else -> true
}

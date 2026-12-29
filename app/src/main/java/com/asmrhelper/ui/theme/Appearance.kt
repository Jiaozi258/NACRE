package com.asmrhelper.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.*

val Pearl = Color(0xFFE0E5EC)
val Iris = Color(0xFF6D5DFC)
val PearlColors = AppColors(
    Pearl, Pearl, Color(0xFFD3DAE5), Color(0xFF343D4D), Color(0xFF505C70),
    Color(0xFF596579), Color.White, Color(0xFFBD3947), Color(0xFF187A70)
)

internal val DarkPearlColors = AppColors(
    Color(0xFF252B36), Color(0xFF252B36), Color(0xFF1B202A), Color(0xFFF4F6FF),
    Color(0xFFDAE0ED), Color(0xFFB8C1D2), Color(0xFF121622), Color(0xFFFF8996), Color(0xFF74DBCE)
)

@Stable
class Appearance(context: Context) {
    private val prefs = context.getSharedPreferences("asmr_settings", Context.MODE_PRIVATE)
    internal val glass = GlassPreferences(prefs)
    internal var playerDark by mutableStateOf<Boolean?>(null)
    var style by mutableStateOf(ThemeStyle.restore(prefs.getString("ui_style", null), prefs.getBoolean("ui_soft", false)))
        private set
    val motion = PlaybackOptions(prefs)
    val soft get() = style == ThemeStyle.PEARL
    var reduced by mutableStateOf(prefs.getBoolean("reduce_motion", false))
        private set
    var musicBase by mutableStateOf(prefs.getBoolean("soft_music_base", !prefs.contains("playback_bg_mode")))
        private set
    var asmrBase by mutableStateOf(prefs.getBoolean("soft_asmr_base", !prefs.contains("bg_color_index")))
        private set
    var tint by mutableIntStateOf(prefs.getInt("soft_accent", -1))
        private set

    var pageMotion by mutableIntStateOf(prefs.getInt("page_motion",0).coerceIn(0,2))
        private set
    fun changePageMotion(value:Int) {
        pageMotion=value.coerceIn(0,2)
        prefs.edit().putInt("page_motion",pageMotion).apply()
    }

    var animatedScenes by mutableStateOf(prefs.getBoolean("animated_scenes", true))
        private set
    var spectrumStyle by mutableIntStateOf(prefs.getInt("spectrum_style", 0).coerceIn(0, 6))
        private set
    fun animateScenes(value: Boolean) {
        animatedScenes = value
        prefs.edit().putBoolean("animated_scenes", value).apply()
    }
    fun chooseSpectrum(value: Int) {
        spectrumStyle = value
        prefs.edit().putInt("spectrum_style", value).apply()
    }

    fun select(value: ThemeStyle) {
        style = value
        if (glass.enabled && musicBase) glass.scene(0)
        prefs.edit().putString("ui_style", value.name).putBoolean("ui_soft", soft).apply()
    }
    fun reduce(value: Boolean) { reduced = value; prefs.edit().putBoolean("reduce_motion", value).apply() }
    fun musicDefault(value: Boolean) { musicBase = value; prefs.edit().putBoolean("soft_music_base", value).apply() }
    fun asmrDefault(value: Boolean) { asmrBase = value; prefs.edit().putBoolean("soft_asmr_base", value).apply() }
    fun accent(value: Int) { tint = value; prefs.edit().putInt("soft_accent", value).apply() }

    companion object {
        fun initialize(context: Context) {
            val p = context.getSharedPreferences("asmr_settings", Context.MODE_PRIVATE)
            if (!p.contains("ui_soft")) {
                val fresh = p.all.isEmpty() && !context.getDatabasePath("asmr_helper.db").exists() &&
                    context.packageManager.getPackageInfo(context.packageName, 0).let { it.firstInstallTime == it.lastUpdateTime }
                p.edit().putBoolean("ui_soft", fresh).apply()
            }
        }
    }
}

val LocalAppearance = staticCompositionLocalOf<Appearance> { error("Missing appearance") }
val Soft: Boolean @Composable @ReadOnlyComposable get() = LocalAppearance.current.soft
val LowMotion: Boolean @Composable @ReadOnlyComposable get() = LocalAppearance.current.reduced

// Render two shadows once on a small software canvas. This also works before Android 12.
// Only the cached layers' opacity changes while a control is being pressed.
private data class ReliefKey(val w: Float, val h: Float, val radius: Float, val depth: Float, val inset: Boolean, val dark: Boolean)

// Sliders, switches and transport buttons share layers between recompositions.
private val layers = object : android.util.LruCache<ReliefKey, Bitmap>(5 * 1024 * 1024) {
    override fun sizeOf(key: ReliefKey, value: Bitmap) = value.byteCount
}

internal fun clearReliefCache() = layers.evictAll()

private fun relief(w: Float, h: Float, radius: Float, depth: Float, inset: Boolean, dark: Boolean): Bitmap {
    val key = ReliefKey(w, h, radius, depth, inset, dark)
    layers.get(key)?.let { return it }
    val pad = depth * 4
    val scale = min(0.65f, 960f / (max(w, h) + pad * 2))
    val bitmap = Bitmap.createBitmap(ceil((w + pad * 2) * scale).toInt().coerceAtLeast(1),
        ceil((h + pad * 2) * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.scale(scale, scale)
    canvas.translate(pad, pad)
    val face = Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (if (dark) DarkPearlColors.background else Pearl).toArgb() }
    val shape = if (inset) {
        canvas.drawPath(face, paint)
        canvas.clipPath(face)
        Path(face).apply {
            fillType = Path.FillType.EVEN_ODD
            addRect(-pad, -pad, w + pad, h + pad, Path.Direction.CW)
        }
    } else face
    fun shadow(offset: Float, color: Int) {
        paint.setShadowLayer(depth * 1.8f, offset, offset, color)
        canvas.drawPath(shape, paint)
    }
    shadow(-depth, if (dark) 0xff3c4555.toInt() else android.graphics.Color.WHITE)
    shadow(depth, if (dark) 0xff0e121a.toInt() else 0xffb8bcc2.toInt())
    layers.put(key, bitmap)
    return bitmap
}

@Composable
fun Modifier.reliefSurface(
    radius: Dp = 24.dp, depth: Dp = 5.dp, inset: Boolean = false,
    pressure: State<Float>? = null, dark: Boolean = LocalThemeColors.current == DarkPearlColors
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val d = depth.toPx()
    val r = radius.toPx().coerceAtMost(min(w, h) / 2)
    val outer = if (!inset) relief(w, h, r, d, false, dark).asImageBitmap() else null
    val inner = if (inset || pressure != null) relief(w, h, r, d, true, dark).asImageBitmap() else null
    val p = (4 * d).roundToInt()
    val start = IntOffset(-p, -p)
    val bounds = IntSize(w.roundToInt() + p * 2, h.roundToInt() + p * 2)
    onDrawBehind {
        val t = pressure?.value ?: if (inset) 1f else 0f
        if (outer != null && t < 1f) drawImage(outer, dstOffset = start, dstSize = bounds, alpha = 1f - t)
        if (inner != null && t > 0f) drawImage(inner, dstOffset = start, dstSize = bounds, alpha = t)
    }
}

@Composable
fun Modifier.softSurface(radius: Dp = 24.dp, depth: Dp = 5.dp, inset: Boolean = false): Modifier =
    if (Ios) iosGlass(radius, inset) else if (Soft) reliefSurface(radius, depth, inset) else this

@Composable
fun Modifier.softAction(
    radius: Dp = 16.dp, selected: Boolean = false, enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    if (Ios || Illustrated) return themeAction(radius, enabled, selected, onClick = onClick)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val amount = animateFloatAsState(if (pressed || selected) 1f else 0f,
        tween(if (LowMotion) 0 else if (pressed) 100 else 175), label = "relief")
    return reliefSurface(radius, 4.dp, pressure = amount)
        .clickable(source, null, enabled, role = Role.Button, onClick = onClick)
}

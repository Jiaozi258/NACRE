package com.asmrhelper.ui.theme

import android.graphics.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*

@Composable
internal fun rememberVapor(atlas: ImageBitmap): VaporScene? {
    var artwork by remember(atlas) { mutableStateOf<VaporArtwork?>(null) }
    LaunchedEffect(atlas) {
        artwork = withContext(Dispatchers.Default) { VaporArtwork.from(atlas.asAndroidBitmap()) }
    }
    return remember(artwork) { artwork?.let { VaporScene(it) } }
}

// Source coordinates are local to the third 512 x 1024 panel of theme_scenes.
internal class VaporArtwork private constructor(val sky: Bitmap, val sun: Bitmap, val sea: Bitmap) {
    companion object {
        private var cached = java.lang.ref.WeakReference<VaporArtwork>(null)
        @Synchronized fun from(src: Bitmap): VaporArtwork {
            cached.get()?.let { return it }
            val source = if (src.config == Bitmap.Config.HARDWARE) src.copy(Bitmap.Config.ARGB_8888, false) else src
            val sky = Bitmap.createBitmap(source, 1024, 0, 512, 259).copy(Bitmap.Config.ARGB_8888, true)
            val sun = Bitmap.createBitmap(216, 172, Bitmap.Config.ARGB_8888)
            // Detach the striped disk. Reconstruct its sky from the two edges of each scanline.
            for (y in 52..221) {
                val left = sky.getPixel(146, y)
                val right = sky.getPixel(366, y)
                for (x in 148..363) {
                    val pixel = sky.getPixel(x, y)
                    if (hypot(x - 256.0, y - 160.0) > 106.5 || Color.red(pixel) < 217 ||
                        Color.blue(pixel) - Color.red(pixel) > -22) continue
                    val t = (x - 146) / 220f
                    fun mix(a: Int, b: Int) = (a + t * (b - a)).roundToInt()
                    sun.setPixel(x - 148, y - 52, pixel)
                    val haze = if (y >= 171) {
                        val height = y - 171
                        Color.rgb(204 + height / 2, 34 + height / 4, 167 + height / 6)
                    } else Color.rgb(mix(Color.red(left), Color.red(right)),
                        mix(Color.green(left), Color.green(right)), mix(Color.blue(left), Color.blue(right)))
                    sky.setPixel(x, y, haze)
                }
            }
            // Fill the hidden part of the sun, revealed as it rises above the mountains.
            for (y in 172..221) {
                val stripe = sun.getPixel(108, y - 52)
                for (x in 151..361) {
                    if (hypot(x - 256.0, y - 160.0) < 105) sun.setPixel(x - 148, y - 52, stripe)
                }
            }
            return VaporArtwork(sky, sun, Bitmap.createBitmap(source, 1024, 259, 512, 631)).also { cached = java.lang.ref.WeakReference(it) }
        }
    }
}

internal class VaporScene(private val art: VaporArtwork) {
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG)
    private val vertices = FloatArray(33 * 24 * 2)
    private val src = Rect()
    private val dst = RectF()
    private val skyline = Path().apply {
        moveTo(140f, 0f); lineTo(370f, 0f); lineTo(370f, 171f)
        lineTo(359f, 172f); lineTo(319f, 202f); lineTo(299f, 211f)
        lineTo(283f, 206f); lineTo(249f, 224f); lineTo(212f, 210f)
        lineTo(164f, 184f); lineTo(140f, 199f); close()
    }
    private val rows = floatArrayOf(889f,893f,897f,902f,909f,917f,927f,942f,963f,991f,1034f)

    fun render(canvas: Canvas, width: Float, height: Float, time: Float) {
        if (width < 1 || height < 1) return
        val save = canvas.save()
        canvas.clipRect(0f, 0f, width, height)
        canvas.scale(width / 512f, height / 1024f)
        // Wind bends the trunks from rooted bases. Crowns respond with a delayed gust.
        var v = 0
        for (row in 0..23) {
            val y = row * 259f / 23
            for (col in 0..32) {
                val x = col * 16f
                val side = min(x, 512f - x)
                val small = side > 52f && y > 144f
                val weight = ((138f - side) / 34f).coerceIn(0f, 1f) *
                    ((if (small) 244f - y else 232f - y) / (if (small) 68f else 127f)).coerceIn(0f, 1f) *
                    ((y - 25f) / 36f).coerceIn(0f, 1f)
                val phase = time * 1.48f - x * .009f + y * .012f
                val gust = sin(phase) + .28f * sin(phase * 2.35f + x * .042f)
                vertices[v++] = x + weight * gust * (if (small) 4f else 7f) * (side / 18f).coerceAtMost(1f)
                vertices[v++] = y + weight * sin(phase * 2f + x * .09f) * 2.7f
            }
        }
        canvas.drawBitmapMesh(art.sky, 32, 23, vertices, 0, null, 0, paint)
        val disk = canvas.save()
        canvas.clipPath(skyline)
        val sunY = 45f + 7f * cos(time * .49f)
        dst.set(148f, sunY, 364f, sunY + 172f)
        canvas.drawBitmap(art.sun, null, dst, paint)
        canvas.restoreToCount(disk)
        // Displace the original reflection, keeping the banks and distant horizon fixed.
        for (y in 0 until 96) {
            val edge = if (y < 25) 126 - y * 2 else 0
            val wave = sin(y * .43f - time * 2.65f) + .55f * sin(y * .84f + time * 1.77f)
            val dx = (wave * (1.5f + y * .077f)).roundToInt()
            src.set(0, y, 512, y + 1)
            dst.set(0f, y + 259f, 512f, y + 260f)
            if (edge > 0) canvas.drawBitmap(art.sea, src, dst, paint)
            val inset = max(edge, 16)
            src.set(inset + dx, y, 512 - inset + dx, y + 1)
            dst.set(edge.toFloat(), y + 259f, 512f - edge, y + 260f)
            canvas.drawBitmap(art.sea, src, dst, paint)
        }
        src.set(0, 96, 512, 631)
        dst.set(0f, 355f, 512f, 890f)
        canvas.drawBitmap(art.sea, src, dst, paint)
        // Replace only the floor. Project the original row spacing and vanishing point.
        line.color = Color.rgb(16, 2, 36)
        canvas.drawRect(0f, 890f, 512f, 1024f, line)
        fun neon(x: Float, y: Float, endX: Float, endY: Float, depth: Float) {
            val d = depth.coerceIn(0f, 1f)
            line.color = Color.rgb(128 + (127 * d).toInt(), 20, 255 - (68 * d).toInt())
            line.alpha = (30 + 44 * d).toInt()
            line.strokeWidth = 7f
            canvas.drawLine(x, y, endX, endY, line)
            line.alpha = (50 + 205 * d).toInt()
            line.strokeWidth = 1.1f + d
            canvas.drawLine(x, y, endX, endY, line)
        }
        for (i in -8..8) neon(256f + 31f * i, 890f, 256f + 96f * i, 1024f, .55f)
        val travel = time * 1.24f % 1f
        for (i in 0 until rows.lastIndex) {
            val y = rows[i] + (rows[i + 1] - rows[i]) * travel
            if (y >= 890) neon(0f, y, 512f, y, (y - 890) / 108)
        }
        canvas.restoreToCount(save)
    }
}

package com.asmrhelper.ui.play

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.asmrhelper.ui.theme.LowMotion
import com.asmrhelper.ui.theme.Ios
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*

private data class Film(val image: ImageBitmap, val points: List<LightPoint>)

private fun developFilm(bitmap: Bitmap, edition: CoverEdition): Film? {
    if (bitmap.isRecycled || bitmap.width.toFloat()/bitmap.height !in .98f..1.02f) return null
    val n = CoverExposure.SIDE
    val small = Bitmap.createScaledBitmap(bitmap, n, n, true)
    val pixels = IntArray(n*n)
    small.getPixels(pixels, 0, n, 0, 0, n, n)
    val light = CoverExposure.develop(edition, pixels) ?: return null
    return Film(Bitmap.createBitmap(light.pixels, n, n, Bitmap.Config.ARGB_8888).asImageBitmap(), light.points)
}

@Composable
internal fun EditionArtwork(
    model: Any, title: String?, edition: CoverEdition?, playing: Boolean,
    edge: Boolean = false
) {
    val scale = if (edge) ContentScale.FillWidth else ContentScale.Crop
    val align = if (edge) Alignment.TopCenter else Alignment.Center
    val transition = Ios && !LowMotion
    val software = edition != null && !LowMotion
    if (!transition && !software) {
        AsyncImage(model, title, Modifier.fillMaxSize(), contentScale = scale, alignment = align)
        return
    }
    val context = LocalContext.current
    // Only keep the Coil cache key. A previous bitmap may be evicted freely.
    val previous = remember { arrayOfNulls<coil.memory.MemoryCache.Key>(1) }
    val request = remember(context, model, software, transition) {
        ImageRequest.Builder(context).data(model).apply {
            if (software) allowHardware(false)
            if (transition) {
                previous[0]?.let { placeholderMemoryCacheKey(it) }
                crossfade(190)
            }
        }.build()
    }
    if (edition == null || !software) {
        AsyncImage(request, title, Modifier.fillMaxSize(),
            contentScale = scale, alignment = align,
            onSuccess = { previous[0] = it.result.memoryCacheKey })
        return
    }
    var bitmap by remember(request) { mutableStateOf<Bitmap?>(null) }
    Box(Modifier.fillMaxSize()) {
        AsyncImage(request, title, Modifier.fillMaxSize(), contentScale = scale, alignment = align,
            onSuccess = { previous[0] = it.result.memoryCacheKey; bitmap = (it.result.drawable as? BitmapDrawable)?.bitmap })
        val source = bitmap ?: return@Box
        if (edition.id !in 23..25) {
            if (playing && !source.isRecycled && source.config != Bitmap.Config.HARDWARE) CoverStage(source, edition)
            return@Box
        }
        var film by remember(source, edition) { mutableStateOf<Film?>(null) }
        LaunchedEffect(source, edition) {
            film = withContext(Dispatchers.Default) { developFilm(source, edition) }
        }
        val light = film ?: return@Box
        if (playing) {
            val phase = rememberInfiniteTransition(label = "cover").animateFloat(
                initialValue = 0f, targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    tween(if (edition == CoverEdition.BLOOM) 8600 else 5400, easing = LinearEasing),
                    initialStartOffset = StartOffset(1240, StartOffsetType.FastForward)
                ),
                label = "light"
            )
            Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                val t = phase.value
                val side = size.width
                drawImage(light.image, dstSize = IntSize(side.roundToInt(), side.roundToInt()))
                if (edition == CoverEdition.BLOOM) {
                    val pivot = Offset(side/2, side/2)
                    rotate(t*360, pivot) {
                        val bright = Color.White.copy(.96f)
                        val dim = Color.White.copy(.15f)
                        val iris = Brush.sweepGradient(listOf(bright, dim, bright, dim, bright), pivot)
                        drawRect(iris, topLeft = Offset(-side,-side), size = androidx.compose.ui.geometry.Size(side*4,side*4),
                            blendMode = BlendMode.DstIn)
                    }
                } else {
                    val foil = edition == CoverEdition.FOIL
                    val slope = if (foil) .38f else -.11f
                    val x = t * 1.82f - .41f
                    val spread = if (foil) .235f else .19f
                    val origin = Offset((x - slope * .5f)*side, .5f*side)
                    val axis = Offset(1f,slope) * (spread*side / (1+slope*slope))
                    val base = Color.White.copy(if (foil) .04f else .14f)
                    drawRect(Brush.linearGradient(
                        0f to base, .34f to Color.White.copy(.36f), .5f to Color.White.copy(.91f),
                        .64f to Color.White.copy(.43f), 1f to base, start = origin-axis, end = origin+axis
                    ), blendMode = BlendMode.DstIn)
                    for (point in light.points) {
                        val distance = abs(point.x + slope*point.y - x)
                        if (distance < .13f) glint(point, 1f-distance/.13f, side, foil)
                    }
                }
            }
        }
    }
}

private fun DrawScope.glint(point: LightPoint, strength: Float, side: Float, foil: Boolean) {
    val p = Offset(point.x*side, point.y*side)
    val radius = side * (.036f + strength * .072f)
    val tint = if (foil && point.x > .5f) Color(0xFFFFCA70) else Color(0xFF99EAFF)
    drawCircle(Brush.radialGradient(listOf(Color.White, tint.copy(.42f), Color.Transparent), p, radius),
        radius, p, alpha = strength)
    val beam = Brush.radialGradient(listOf(Color.White, Color.Transparent), p, radius)
    rotate(if (foil) 14f else -15f, p) {
        drawLine(beam, p-Offset(radius,0f), p+Offset(radius,0f), side*.0035f, alpha = strength)
        if (foil) drawLine(beam, p-Offset(0f,radius), p+Offset(0f,radius), side*.002f, alpha = strength)
    }
}

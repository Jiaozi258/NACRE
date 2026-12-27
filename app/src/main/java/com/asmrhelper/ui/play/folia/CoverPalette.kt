package com.asmrhelper.ui.play.folia
import kotlinx.coroutines.sync.withLock

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.Coil
import coil.request.ImageRequest
import com.asmrhelper.util.opaqueArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val paletteCache = android.util.LruCache<String,Pair<Long,Long>>(32)

// Weight by area and distance. Tiny logos should not define the whole backdrop.
internal fun coverTones(colors: List<Pair<Int,Int>>): Pair<Long,Long>? {
    val (first,n) = colors.maxByOrNull { it.second } ?: return null
    fun distance(rgb: Int): Int {
        fun diff(shift:Int) = ((first shr shift) and 255) - ((rgb shr shift) and 255)
        val r=diff(16); val g=diff(8); val b=diff(0)
        return 2*r*r+3*g*g+2*b*b
    }
    val threshold = maxOf(colors.sumOf { it.second } / 20, n/10, 1)
    val second = colors.filter { it.second >= threshold && it.first != first }
        .maxByOrNull { distance(it.first).toLong()*it.second }?.first ?: first
    return opaqueArgb(first) to opaqueArgb(second)
}

@Composable
fun rememberCoverPalette(
    model: Any?,
    fallbackPrimary: Long,
    fallbackSecondary: Long
): Pair<Long, Long> {
    val context = LocalContext.current
    val loader = Coil.imageLoader(context)
    val fallback = fallbackPrimary to fallbackSecondary
    val key = (model as? String)?.takeIf { it.startsWith("http") }
    val cached = remember(key) { key?.let(paletteCache::get) }
    if (cached != null) return cached
    val state = remember(model, fallback) { mutableStateOf(fallback) }
    LaunchedEffect(model, loader, fallback) {
        if (model == null) {
            return@LaunchedEffect
        }
        state.value = withContext(Dispatchers.IO) {
            try {
                val bitmap = if (model is Bitmap && model.config != Bitmap.Config.HARDWARE) model
                    else loader.execute(ImageRequest.Builder(context).data(model).size(192)
                        .allowHardware(false).build()).drawable?.toBitmap()
                val swatches = bitmap?.let { Palette.from(it).clearFilters().resizeBitmapArea(128*128)
                    .maximumColorCount(16).generate().swatches } ?: return@withContext fallback
                val colors = coverTones(swatches.map { it.rgb to it.population }) ?: return@withContext fallback
                if (key != null) paletteCache.put(key,colors)
                colors
            } catch (_: Exception) {
                fallback
            }
        }
    }
    return state.value
}

/**
 * 本地音频文件的内嵌封面图（MediaMetadataRetriever.embeddedPicture）。
 * 非本地/无内嵌图返回 null。用于让背景模糊封面与小封面（通知栏/锁屏）保持一致，
 * 避免本地歌曲的背景只剩主题色、与真实封面"匹配不上"。
 */
private val artMutex = kotlinx.coroutines.sync.Mutex()
private var lastFile: String? = null
private var lastBitmap = java.lang.ref.WeakReference<Bitmap>(null)

@Composable
fun rememberEmbeddedArt(filePath: String?): Bitmap? {
    if (filePath.isNullOrBlank()) return null
    val context = LocalContext.current
    val state = remember(filePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(filePath) {
        state.value = withContext(Dispatchers.IO) {
            runCatching {
                artMutex.withLock {
                    val reuse = if (filePath==lastFile) lastBitmap.get()?.takeUnless { it.isRecycled } else null
                    reuse ?: com.asmrhelper.util.embeddedArtwork(context,filePath,1280)?.also {
                        lastFile=filePath
                        lastBitmap=java.lang.ref.WeakReference(it)
                    }
                }
            }.getOrNull()
        }
    }
    return state.value
}

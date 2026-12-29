package com.asmrhelper.ui.discover
import com.asmrhelper.ui.components.MotionIcon as Icon
import com.asmrhelper.ui.components.MotionButton as IconButton

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.asmrhelper.R
import com.asmrhelper.domain.model.music.RemotePlaylist
import com.asmrhelper.ui.theme.*
import kotlin.math.*
import kotlin.random.Random

@Composable
internal fun CollectionCover(url: String?) {
    Box(Modifier.fillMaxSize().background(DarkSurfaceVariant), contentAlignment = Alignment.Center) {
        Icon(Icons.Filled.MusicNote, null, Modifier.size(32.dp), tint = TextSecondary)
        if (!url.isNullOrBlank()) AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
internal fun CollectionTile(name: String, cover: String?, modifier: Modifier, open: () -> Unit) {
    Column(modifier.clip(themeShape(16.dp)).clickable(onClick = open)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(themeShape(16.dp))) {
            CollectionCover(cover)
        }
        Text(name, Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            fontSize = 15.sp, lineHeight = 20.sp, fontWeight = themeWeight(FontWeight.SemiBold),
            maxLines = 2, overflow = TextOverflow.Ellipsis, color = TextPrimary)
    }
}

// Fixed world coordinates in dp. Only the viewport changes with screen size and zoom.
internal data class Spot(val x: Float, val y: Float) {
    fun overlaps(other: Spot) = abs(x - other.x) < 128f && abs(y - other.y) < 186f
}

internal fun initialSpots(ids: List<String>): Map<String, Spot> {
    val columns = ceil(sqrt(ids.size * 1.3)).toInt().coerceAtLeast(1)
    val rows = (ids.size + columns - 1) / columns
    return ids.shuffled(Random(ids.firstOrNull().hashCode())).mapIndexed { i, id ->
        val count = min(columns, ids.size - i / columns * columns)
        val jitter = Random(id.hashCode())
        val x = (i % columns - (count - 1) / 2f) * 166f + jitter.nextInt(-15, 16)
        val y = (i / columns - (rows - 1) / 2f) * 224f + jitter.nextInt(-17, 18)
        id to Spot(x, y)
    }.toMap()
}

internal fun placeCard(spots: Map<String, Spot>, id: String, target: Spot): Map<String, Spot> {
    val hits = spots.filter { (key, pos) -> key != id && target.overlaps(pos) }
    return when (hits.size) {
        0 -> spots + (id to target)
        1 -> spots + (id to hits.values.first()) + (hits.keys.first() to spots.getValue(id))
        else -> spots
    }
}

@Composable
internal fun PlaylistMap(items: List<RemotePlaylist>, source: String, bottom: Dp, pageActive: Boolean, open: (RemotePlaylist) -> Unit) {
    val playlists = remember(items) { items.distinctBy { it.id } }
    val ids = remember(playlists) { playlists.map { it.id } }
    val defaults = remember(ids) { initialSpots(ids) }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("playlist_map", Context.MODE_PRIVATE) }
    var hintVisible by remember { mutableStateOf(false) }
    LaunchedEffect(pageActive) {
        if (pageActive && !prefs.getBoolean("hint_seen", false)) {
            hintVisible = true
            prefs.edit().putBoolean("hint_seen", true).apply()
            kotlinx.coroutines.delay(6000)
        }
        hintVisible = false
    }
    val prefix = "$source:${ids.first()}:"
    var spots by remember(ids, prefix) {
        val restored = defaults.mapValues { (id, pos) ->
            Spot(prefs.getFloat("$prefix$id:x", pos.x), prefs.getFloat("$prefix$id:y", pos.y))
        }
        mutableStateOf(if (ids.indices.any { i -> (0 until i).any { j ->
            restored.getValue(ids[i]).overlaps(restored.getValue(ids[j]))
        } }) defaults else restored)
    }
    var cameraX by rememberSaveable(prefix) { mutableFloatStateOf(0f) }
    var cameraY by rememberSaveable(prefix) { mutableFloatStateOf(0f) }
    var scale by rememberSaveable(prefix) { mutableFloatStateOf(1f) }
    var moving by remember { mutableStateOf<String?>(null) }
    var delta by remember { mutableStateOf(Offset.Zero) }
    fun center() { cameraX = 0f; cameraY = 0f; scale = 1f }
    fun save(layout: Map<String, Spot>) {
        spots = layout
        val edit = prefs.edit()
        layout.forEach { (id, pos) ->
            edit.putFloat("$prefix$id:x", pos.x).putFloat("$prefix$id:y", pos.y)
        }
        edit.apply()
    }
    val density = LocalDensity.current.density
    val maxX = remember(defaults) { defaults.values.maxOf { abs(it.x) } + 90f }
    val maxY = remember(defaults) { defaults.values.maxOf { abs(it.y) } + 108f }
    val quiet = LowMotion
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val viewportHeight = maxHeight.value
        val cx = maxWidth.value / 2f
        val cy = ((maxHeight.value - bottom.value - 40f).coerceAtLeast(0f) / 2f + 40f).coerceAtMost(maxHeight.value / 2f)
        Box(Modifier.fillMaxSize().pointerInput(cx, cy, density, ids) {
            detectTransformGestures { focal, pan, zoom, _ ->
                if (moving == null) {
                    val next = (scale * zoom).coerceIn(.55f, 1.5f)
                    val shift = 1f / scale - 1f / next
                    cameraX = (cameraX + (focal.x / density - cx) * shift - pan.x / density / next).coerceIn(-maxX, maxX)
                    cameraY = (cameraY + (focal.y / density - cy) * shift - pan.y / density / next).coerceIn(-maxY, maxY)
                    scale = next
                }
            }
        }) {
            playlists.forEach { playlist ->
                val id = playlist.id
                val pos = spots.getValue(id)
                val held = moving == id
                val x = cx + (pos.x - cameraX) * scale + if (held) delta.x / density else 0f
                val y = cy + (pos.y - cameraY) * scale + if (held) delta.y / density else 0f
                if (held || (x in -110f..(cx * 2 + 110f) && y in -155f..(viewportHeight + 155f))) key(id) {
                    Box(Modifier.absoluteOffset {
                        IntOffset(((x - 60) * density).roundToInt(), ((y - 88) * density).roundToInt())
                    }.width(120.dp).zIndex(if (held) 1f else 0f)
                        .graphicsLayer {
                            scaleX = scale * if (held && !quiet) 1.06f else 1f
                            scaleY = scaleX
                        }.pointerInput(id, ids, density) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { moving = id; delta = Offset.Zero },
                                onDragCancel = { moving = null },
                                onDragEnd = {
                                    val origin = spots.getValue(id)
                                    val target = Spot(
                                        (origin.x + delta.x / density / scale).coerceIn(-maxX, maxX),
                                        (origin.y + delta.y / density / scale).coerceIn(-maxY, maxY))
                                    save(placeCard(spots, id, target))
                                    moving = null
                                }
                            ) { change, distance -> change.consume(); delta += distance * scale }
                        }) {
                        CollectionTile(playlist.name, playlist.coverUrl, Modifier.fillMaxWidth()) { open(playlist) }
                    }
                }
            }
        }
        Row(Modifier.align(Alignment.TopEnd).background(DarkBackground.copy(alpha = .88f), themeShape(16.dp)),
            verticalAlignment = Alignment.CenterVertically) {
            if (hintVisible) Text(stringResource(R.string.library_hint),
                Modifier.weight(1f).padding(start = 16.dp), color = TextSecondary, fontSize = 12.sp)
            IconButton({ center() }) {
                Icon(Icons.Filled.MyLocation, stringResource(R.string.library_center), tint = TextPrimary)
            }
            IconButton({ center(); save(defaults) }, enabled = spots != defaults) {
                Icon(Icons.Filled.RestartAlt, stringResource(R.string.library_reset),
                    tint = if (spots == defaults) TextHint else TextPrimary)
            }
        }
    }
}

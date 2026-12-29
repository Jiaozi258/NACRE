package com.asmrhelper.ui.discover
import com.asmrhelper.ui.components.MotionIcon as Icon
import com.asmrhelper.ui.components.MotionButton as IconButton

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import com.asmrhelper.R
import com.asmrhelper.domain.model.Audio
import com.asmrhelper.ui.play.folia.rememberEmbeddedArt
import com.asmrhelper.ui.theme.*
import kotlin.math.*

internal class ScrollThreshold(private val threshold: Float) {
    private var distance = 0f
    fun move(y: Float): Boolean? {
        if (distance * y < 0) distance = 0f
        distance += y
        if (abs(distance) < threshold) return null
        distance = 0f
        return y < 0
    }
}

@Composable
internal fun rememberPlayerScroll(compact: MutableState<Boolean>): NestedScrollConnection {
    val threshold = with(LocalDensity.current) { 32.dp.toPx() }
    return remember(threshold, compact) {
        object : NestedScrollConnection {
            private val trigger = ScrollThreshold(threshold)
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && abs(consumed.y) > abs(consumed.x)) {
                    trigger.move(consumed.y)?.let { compact.value = it }
                }
                return Offset.Zero
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DiscoveryPlayer(
    track: Audio, title: String, playing: Boolean, fraction: Float, compact: MutableState<Boolean>,
    toggle: () -> Unit, next: () -> Unit, open: () -> Unit
) {
    val quiet = LowMotion
    val small = compact.value
    val accent = LocalAccentColor.current
    val art = track.coverUrl?.takeIf { it.isNotBlank() } ?: key(track.filePath) {
        rememberEmbeddedArt(track.filePath.takeUnless { it.startsWith("http") })
    }
    val shrink by animateFloatAsState(if (small) 1f else 0f,
        if (quiet) snap() else spring(.84f, 520f), label = "miniPlayer")
    // This container has no background or pointer handler. Only the visible player receives taps.
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
        val density = LocalDensity.current
        val spaceX = with(density) { (maxWidth - 52.dp).toPx().coerceAtLeast(0f) }
        val spaceY = with(density) { (maxHeight - 52.dp).toPx().coerceAtLeast(0f) }
        var x by remember { mutableFloatStateOf(1f) }
        var y by remember { mutableFloatStateOf(1f) }
        var dragging by remember { mutableStateOf(false) }
        val edge by animateFloatAsState(x, if (dragging || quiet) snap() else spring(.8f, 560f), label = "playerEdge")
        val t = shrink.coerceIn(0f, 1f)
        val width = maxWidth - (maxWidth - 52.dp) * t
        val height = (68 - 16 * t).dp
        val drag = if (!small) Modifier else Modifier.pointerInput(spaceX, spaceY) {
            fun settle() { dragging = false; x = if (x < .5f) 0f else 1f }
            detectDragGestures(onDragStart = { dragging = true }, onDragEnd = { settle() },
                onDragCancel = { settle() }) { change, delta ->
                change.consume()
                x = (x + delta.x / spaceX.coerceAtLeast(1f)).coerceIn(0f, 1f)
                y = (y + delta.y / spaceY.coerceAtLeast(1f)).coerceIn(0f, 1f)
            }
        }
        Box(Modifier.align(androidx.compose.ui.AbsoluteAlignment.BottomLeft)
            .absoluteOffset { IntOffset((spaceX * t * edge).roundToInt(), (-spaceY * t * (1f - y)).roundToInt()) }
            .size(width, height).then(drag)
            .then(if (t >= .99f) Modifier else if (Styled) Modifier.panel(34.dp, opaque = true)
                else Modifier.background(DarkSurface, CircleShape))
            .clip(CircleShape)
            .combinedClickable(onClickLabel = if (small) stringResource(R.string.mini_expand) else title,
                onLongClickLabel = stringResource(if (playing) R.string.play_pause else R.string.play_play),
                onLongClick = toggle, onClick = { if (small) compact.value = false else open() }),
            contentAlignment = Alignment.CenterStart) {
            val coverSize = (46 + t * 6).dp
            Box(Modifier.padding(start = (11 * (1 - t)).dp).size(coverSize).clip(CircleShape)
                .background(DarkSurfaceVariant), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.MusicNote, null, tint = TextPrimary)
                if (art != null) AsyncImage(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Canvas(Modifier.fillMaxSize().padding(1.5.dp)) {
                    drawArc(accent, -90f, 360f * fraction.coerceIn(0f, 1f), false, style = Stroke(2.dp.toPx()))
                }
            }
            if (width > 164.dp && t < .68f) {
                val stagger = Ios && !quiet
                fun arrival(limit: Float) = if (!stagger) Modifier else Modifier.graphicsLayer {
                    val visible = ((limit - t) / .22f).coerceIn(0f, 1f)
                    alpha = visible
                    translationX = (1f - visible) * -8.dp.toPx()
                }
                Row(Modifier.fillMaxWidth().padding(start = 66.dp, end = 6.dp)
                    .graphicsLayer { alpha = if (stagger) 1f else (1f - t / .68f).coerceIn(0f, 1f) },
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f).then(arrival(.32f)), color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    IconButton(toggle, arrival(.46f), enabled = !stagger || t < .46f) {
                        Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            stringResource(if (playing) R.string.play_pause else R.string.play_play), tint = accent)
                    }
                    IconButton(next, arrival(.54f), enabled = !stagger || t < .54f) {
                        Icon(Icons.Filled.SkipNext, stringResource(R.string.play_next_track), tint = TextPrimary)
                    }
                }
            }
        }
    }
}

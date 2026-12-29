package com.asmrhelper.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.Subject
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.asmrhelper.ui.theme.*
import androidx.compose.foundation.interaction.PressInteraction
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance

// Share only vector geometry. Color and interaction state belong to each control.
private val shapes = mutableMapOf<String, ImageVector>()
private fun symbol(name: String): ImageVector? {
    shapes[name]?.let { return it }
    val path = when (name) {
        "ChevronRight" -> "M9 5L16 12L9 19"
        "ArrowBack", "ChevronLeft", "KeyboardArrowLeft" -> "M15 4L7 12L15 20"
        "KeyboardArrowDown", "ExpandMore" -> "M5 9L12 16L19 9"
        "KeyboardArrowUp" -> "M5 15L12 8L19 15"
        "Close" -> "M6 6L18 18M18 6L6 18"
        "Add" -> "M12 4V20M4 12H20"
        "Check", "Done" -> "M4 12L10 18L20 6"
        "Repeat", "Loop" -> "M3 11V10Q3 6 7 6H20L17 3M20 6L17 9M21 13V14Q21 18 17 18H4L7 21M4 18L7 15"
        "Shuffle" -> "M3 6C11 6 12 18 18 18H21L18 15M21 18L18 21M3 18Q7 18 10 14M14 10Q16 6 19 6H21L18 3M21 6L18 9"
        "Stop" -> "M4 7H20L17 4M20 7L17 10M4 17H20L17 14M20 17L17 20"
        "QueueMusic", "PlaylistPlay" -> "M4 6H20M4 12H12M4 18H12M17 11L21 14.5L17 18Z"
        "PlaylistAdd" -> "M4 6H20M4 12H11M4 18H11M18 11V19M14 15H22"
        "Subtitles" -> "M6 4H18Q21 4 21 7V15Q21 18 18 18H11L6 21V18Q3 18 3 15V7Q3 4 6 4ZM7 9H17M7 13H14"
        "GraphicEq" -> "M3 10V14M7.5 6V18M12 3V21M16.5 8V16M21 10V14"
        "Tune" -> "M3 7H6M12 7H21M3 17H12M18 17H21M6 7A3 3 0 1 0 12 7A3 3 0 1 0 6 7M12 17A3 3 0 1 0 18 17A3 3 0 1 0 12 17"
        "Share" -> "M8 9H6Q4 9 4 11V19Q4 21 6 21H18Q20 21 20 19V11Q20 9 18 9H16M12 14V2L8 6M12 2L16 6"
        "FavoriteBorder", "Favorite" -> "M12 20C10 18.7 3 14 3 9A4.9 4.9 0 0 1 12 6A4.9 4.9 0 0 1 21 9C21 14 14 18.7 12 20Z"
        "Search" -> "M3 10A7 7 0 1 0 17 10A7 7 0 1 0 3 10M15 15L21 21"
        "Person" -> "M8 7A4 4 0 1 0 16 7A4 4 0 1 0 8 7M4 20Q4 14 12 14Q20 14 20 20Z"
        "Timer" -> "M4 13A8 8 0 1 0 20 13A8 8 0 1 0 4 13M10 2H14M12 13L15 9M18 7L20 5"
        "Delete" -> "M4 6H20M9 3H15M6 6L7 19Q7 21 9 21H15Q17 21 17 19L18 6M10 10V17M14 10V17"
        "Info" -> "M3 12A9 9 0 1 0 21 12A9 9 0 1 0 3 12M11 11H12V16H13M12 7.5V7.6"
        "Album" -> "M3 12A9 9 0 1 0 21 12A9 9 0 1 0 3 12M9 12A3 3 0 1 0 15 12A3 3 0 1 0 9 12"
        "MoreHoriz", "MoreVert" -> "M5 12H5.1M12 12H12.1M19 12H19.1"
        "MusicNote" -> "M8 17V6L20 3V14M8 9L20 6M8 17C8 13 2 15 2 18C2 22 8 20 8 17ZM20 14C20 10 14 12 14 15C14 19 20 17 20 14Z"
        "RepeatOne" -> "M3 11V10Q3 6 7 6H20L17 3M20 6L17 9M21 13V14Q21 18 17 18H4L7 21M4 18L7 15M11 11L12.5 10V14"
        else -> return null
    }
    val ink = SolidColor(Color.Black)
    return ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        .addPath(PathParser().parsePathString(path).toNodes(),
            fill = if (name == "Favorite") ink else null, stroke = ink,
            strokeLineWidth = if (name.startsWith("More")) 3.7f else 1.85f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        .build().also { shapes[name] = it }
}

private fun outline(name: String, source: ImageVector) = symbol(name) ?: when (name) {
    "Group" -> Icons.Outlined.Group
    "Schedule" -> Icons.Outlined.Schedule
    "Notes" -> Icons.AutoMirrored.Outlined.Notes
    "Image" -> Icons.Outlined.Image
    "HighQuality" -> Icons.Outlined.HighQuality
    "Edit" -> Icons.Outlined.Edit
    "RateReview" -> Icons.Outlined.RateReview
    "Build" -> Icons.Outlined.Build
    "ContentCut" -> Icons.Outlined.ContentCut
    "LibraryMusic" -> Icons.Outlined.LibraryMusic
    "Slideshow" -> Icons.Outlined.Slideshow
    "Bedtime" -> Icons.Outlined.Bedtime
    "Settings" -> Icons.Outlined.Settings
    "Bluetooth" -> Icons.Outlined.Bluetooth
    "SwapVert" -> Icons.Outlined.SwapVert
    "Mic" -> Icons.Outlined.Mic
    "Logout" -> Icons.AutoMirrored.Outlined.Logout
    "Lock" -> Icons.Outlined.Lock
    "Palette" -> Icons.Outlined.Palette
    "Storage" -> Icons.Outlined.Storage
    "AutoAwesome" -> Icons.Outlined.AutoAwesome
    "Equalizer" -> Icons.Outlined.Equalizer
    "Nature" -> Icons.Outlined.Nature
    "Subject" -> Icons.AutoMirrored.Outlined.Subject
    "History" -> Icons.Outlined.History
    "Swipe" -> Icons.Outlined.Swipe
    "Translate" -> Icons.Outlined.Translate
    "Accessibility" -> Icons.Outlined.Accessibility
    "Vibration" -> Icons.Outlined.Vibration
    "UnfoldMore" -> Icons.Outlined.UnfoldMore
    "CheckCircle" -> Icons.Outlined.CheckCircle
    "FileOpen" -> Icons.Outlined.FileOpen
    "Folder" -> Icons.Outlined.Folder
    "Refresh" -> Icons.Outlined.Refresh
    "Tv" -> Icons.Outlined.Tv
    "SmartDisplay" -> Icons.Outlined.SmartDisplay
    "Link" -> Icons.Outlined.Link
    "VolumeUp" -> Icons.AutoMirrored.Outlined.VolumeUp
    "ArrowDropDown" -> Icons.Outlined.ArrowDropDown
    "CreateNewFolder" -> Icons.Outlined.CreateNewFolder
    "Today" -> Icons.Outlined.Today
    "Leaderboard" -> Icons.Outlined.Leaderboard
    "Explore" -> Icons.Outlined.Explore
    "MyLocation" -> Icons.Outlined.MyLocation
    "RestartAlt" -> Icons.Outlined.RestartAlt
    "Headphones" -> Icons.Outlined.Headphones
    "LibraryBooks" -> Icons.AutoMirrored.Outlined.LibraryBooks
    else -> source
}

private val LocalButtonSource = compositionLocalOf<MutableInteractionSource?> { null }

// Only the transport controls subscribe to releases. No idle animation loop,
// and a new tap cancels the previous handoff without delaying audio commands.
@Composable
private fun releaseProgress(): Animatable<Float, AnimationVector1D>? {
    val source = LocalButtonSource.current ?: return null
    val progress = remember(source) { Animatable(1f) }
    LaunchedEffect(source) {
        source.interactions.filterIsInstance<PressInteraction.Release>().collectLatest {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(225))
        }
    }
    return progress
}

@Composable
internal fun MotionButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    interactionSource: MutableInteractionSource? = null, content: @Composable () -> Unit
) {
    if (!Ios || LowMotion) {
        IconButton(onClick, modifier, enabled, colors, interactionSource, content)
        return
    }
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(if (pressed) .96f else 1f,
        if (pressed) tween(65) else spring(.74f, 560f), label = "press")
    IconButton(onClick, modifier.graphicsLayer {
        scaleX = scale.value
        scaleY = scaleX
    }, enabled, colors, source) {
        CompositionLocalProvider(LocalButtonSource provides source) { content() }
    }
}

@Composable
internal fun MusicPearl(
    icon: ImageVector, label: String, onClick: () -> Unit,
    modifier: Modifier = Modifier, primary: Boolean = false
) {
    if (!Ios) return PearlIcon(icon, label, onClick, modifier, primary)
    val name = icon.name.substringAfterLast('.')
    val surface = when {
        primary -> Modifier.iosGlass(30.dp, main = true)
        name == "Tune" || name == "MoreHoriz" || name == "Settings" -> Modifier.iosGlass(24.dp)
        else -> Modifier
    }
    MotionButton(onClick, modifier.size(if (primary) 60.dp else 46.dp).then(surface)) {
        MotionIcon(icon, label, Modifier.size(if (primary) 33.dp else 25.dp), TextPrimary)
    }
}

@Composable
private fun SkipGlyph(next: Boolean, label: String?, tint: Color, modifier: Modifier) {
    val progress = releaseProgress()
    val triangle = remember { Path().apply {
        moveTo(0f, 6.6f)
        quadraticTo(0f, 5f, 1.4f, 6f)
        lineTo(9f, 11f)
        quadraticTo(10.5f, 12f, 9f, 13f)
        lineTo(1.4f, 18f)
        quadraticTo(0f, 19f, 0f, 17.4f)
        close()
    } }
    Canvas(modifier.size(24.dp).semantics { if (label != null) contentDescription = label }) {
        scale((if (next) 1 else -1) * size.width / 24f, size.height / 24f, androidx.compose.ui.geometry.Offset.Zero) {
            translate(if (next) 0f else -24f, 0f) {
                val t = progress?.value ?: 1f
                for (i in -1..1) {
                    val x = i + t
                    val opacity = (if (x < 0) x + 1f else 2f - x).coerceIn(0f, 1f)
                    if (opacity > 0f) translate(2.4f + 9.4f * x, 0f) {
                        drawPath(triangle, tint, opacity)
                    }
                }
            }
        }
    }
}

@Composable
internal fun MotionIcon(
    imageVector: ImageVector, contentDescription: String?, modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    if (!Ios) return Icon(imageVector, contentDescription, modifier, tint)
    val name = imageVector.name.substringAfterLast('.')
    when (name) {
        "PlayArrow", "Pause" -> TransportGlyph(name == "Pause", contentDescription, tint, modifier.size(24.dp))
        "SkipNext", "SkipPrevious" -> SkipGlyph(name == "SkipNext", contentDescription, tint, modifier)
        "QueueMusic", "PlaylistPlay" -> {
            val progress = releaseProgress()
            Icon(symbol(name)!!, contentDescription, modifier.drawWithContent {
                val t = progress?.value ?: 1f
                if (t == 1f) drawContent() else {
                    for (i in 0..2) {
                        val part = ((t - i * .12f) / .76f).coerceIn(0f, 1f)
                        val top = if (i == 0) 0f else size.height * (.125f + .25f * i)
                        clipRect(top = top, bottom = if (i == 2) size.height else size.height * (.375f + .25f * i)) {
                            translate(left = size.width * .36f * part * (1f - part)) {
                                this@drawWithContent.drawContent()
                            }
                        }
                    }
                }
            }, tint)
        }
        "Favorite", "FavoriteBorder" -> {
            val fill = animateFloatAsState(if (name == "Favorite") 1f else 0f,
                if (LowMotion) snap() else tween(190), label = "heart")
            val heart = androidx.compose.ui.graphics.vector.rememberVectorPainter(symbol("Favorite")!!)
            val filter = remember(tint) { ColorFilter.tint(tint) }
            Icon(symbol("FavoriteBorder")!!, contentDescription, modifier.drawWithContent {
                val t = fill.value
                scale(1f + .40f * t * (1f - t)) {
                    this@drawWithContent.drawContent()
                    if (t > 0f) clipRect(top = size.height * (1 - t)) {
                        with(heart) { draw(size, colorFilter = filter) }
                    }
                }
            }, tint)
        }
        "Repeat", "RepeatOne", "Stop", "Shuffle", "Loop" ->
            Crossfade(name, modifier, animationSpec = if (LowMotion) snap() else tween(160), label = "repeat") {
                Icon(symbol(it)!!, contentDescription, tint = tint)
            }
        else -> Icon(outline(name, imageVector), contentDescription, modifier, tint)
    }
}

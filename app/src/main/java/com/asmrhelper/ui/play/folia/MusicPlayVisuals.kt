package com.asmrhelper.ui.play.folia
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.draw.clip

import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.style.LineBreak
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.isActive
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlin.math.roundToInt
import com.asmrhelper.ui.play.expandIsland
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.asmrhelper.ui.theme.*
import com.asmrhelper.ui.components.AppSlider as Slider
import com.asmrhelper.ui.components.TransportGlyph
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import com.asmrhelper.ui.theme.bassMotion
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import com.asmrhelper.ui.components.MotionIcon as Icon
import com.asmrhelper.ui.components.MotionButton as IconButton
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.asmrhelper.R
import com.asmrhelper.domain.model.LoopMode
import com.asmrhelper.domain.model.PlaybackBackgroundMode
import com.asmrhelper.ui.theme.DarkSurfaceVariant
import com.asmrhelper.ui.theme.GlassSurface
import com.asmrhelper.ui.theme.HairlineBorder
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary
import com.asmrhelper.util.Duotone
import com.asmrhelper.util.LyricScrollStyle
import com.asmrhelper.ui.play.LiveSpectrum
import com.asmrhelper.util.WordLyricLine
import com.asmrhelper.util.currentLineIndex
import kotlinx.coroutines.delay

/**
 * 全屏播放背景。音频采样仅在可视化绘制层读取。
 */
@Composable
internal fun rememberPlaybackColors(coverModel: Any?, contrastMode: Boolean): Pair<Color, Color> {
    val accent = LocalAccentColor.current
    val fallbackPrimary = accent.toArgb().toLong() and 0xFFFFFFFFL
    val fallbackSecondary = Duotone.darken(fallbackPrimary,55)
    val original = rememberCoverPalette(coverModel, fallbackPrimary, fallbackSecondary)
    val (primaryLong, secondaryLong) = Duotone.palette(original.first, original.second, contrastMode)
    val primary = Color(primaryLong.toInt())
    val secondary = Color(secondaryLong.toInt())
    return primary to secondary
}

@Composable
fun AudioReactiveBackground(
    coverUrl: String?,
    visualSource: com.asmrhelper.ui.play.PlayViewModel,
    modifier: Modifier = Modifier,
    mode: PlaybackBackgroundMode = PlaybackBackgroundMode.BLURRED_COVER,
    visualizerEnabled: Boolean = true,
    contrastMode: Boolean = false,
    coverFilePath: String? = null,
    customImagePath: String? = null,
    existingArt: Any? = null,
    lyricLayer: Boolean = false,
    normalPlayer: Boolean = false,
    palette: Pair<Color, Color>? = null,
    blurCustomImage: Boolean = false,
    motionActive: Boolean = true
) {
    // 封面源统一：在线 coverUrl 优先，否则本地文件的内嵌图（保证背景模糊图与真实封面一致）
    val embeddedArt = rememberEmbeddedArt(coverFilePath)
    val coverModel: Any? = existingArt ?: coverUrl?.takeIf { it.isNotBlank() } ?: embeddedArt
    val (primary, secondary) = palette ?: rememberPlaybackColors(coverModel, contrastMode)

    val plain = Styled && LocalAppearance.current.musicBase
    val albumFlow = Ios && plain && glassPrefs.background > 0
    val quiet = LowMotion || (Ios && !glassPrefs.motion)
    val elapsed = remember { mutableLongStateOf(0L) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val animate = motionActive && !quiet && !com.asmrhelper.ui.theme.modalVisible && (albumFlow || !plain && when (mode) {
        PlaybackBackgroundMode.SYSTEM_SOLID -> false
        PlaybackBackgroundMode.CUSTOM_IMAGE -> customImagePath != null
        else -> true
    })
    LaunchedEffect(animate,lifecycle,albumFlow) {
        if (animate) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var previous = withFrameMillis { it }
            while (isActive) {
                kotlinx.coroutines.delay(25L)
                withFrameMillis {
                    elapsed.longValue += (it-previous).coerceIn(0L,80L)
                    previous = it
                }
            }
        }
    }
    // Read the clock only in draw/layer blocks. Pauses retain the current phase.
    fun zoom() = if (quiet) 1f else 1.09f - .09f*kotlin.math.cos(
        (elapsed.longValue % 32000L) * (kotlin.math.PI.toFloat() / 16000f))
    fun pulse() = if (quiet) 1f else .9f - .1f*kotlin.math.cos(
        (elapsed.longValue % 5200L) * (kotlin.math.PI.toFloat() / 2600f))

    Box(modifier = modifier.clipToBounds()) {
        if (albumFlow) AlbumFlow(primary,secondary,elapsed)
        else if (plain) {
            val active = motionActive && !quiet && !modalVisible
            Box(Modifier.fillMaxSize().sceneBackdrop(
                beat=if (active) bassMotion(visualSource) else null,running=active))
        }
        else when (mode) {
            PlaybackBackgroundMode.BLURRED_COVER -> {
                Box(modifier = Modifier.fillMaxSize().background(primary)) {
                    if (coverModel != null) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { scaleX = zoom(); scaleY = scaleX }
                                .backdropBlur(40.dp)
                                .alpha(0.62f)
                        )
                    }
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Brush.linearGradient(listOf(primary.copy(alpha = .58f),
                            secondary.copy(alpha = .35f * pulse()), primary.copy(alpha = .50f))))
                    }
                    // Confine the dimming to generated cover blur. User photos keep their exposure.
                    val shade = remember(primary, secondary) {
                        val peak = maxOf(primary.luminance(), secondary.luminance())
                        .18f + .44f * kotlin.math.sqrt(peak)
                    }
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = shade)))
                }
            }
            PlaybackBackgroundMode.FOLIA_DUOTONE -> {
                val (a, b) = remember(primary, secondary) {
                    com.asmrhelper.ui.play.flowColors(primary, secondary)
                }
                Box(Modifier.fillMaxSize().drawWithCache {
                    val r = size.maxDimension.coerceAtLeast(1f)
                    val c = Offset(size.width/2f,size.height/2f)
                    val axis = Offset(.36f*r,0f)
                    val wash = Brush.linearGradient(listOf(a,b),c-axis,c+axis)
                    fun pool(color:Color) = Brush.radialGradient(
                        listOf(color,color.copy(.57f),color.copy(0f)),c,r*.71f)
                    val left = pool(a)
                    val right = pool(b)
                    onDrawBehind {
                        val drift = if (quiet) .5f else (elapsed.longValue % 19500L)/19500f
                        val angle = drift*2f*kotlin.math.PI.toFloat()
                        val x = size.width*.38f*kotlin.math.sin(angle)
                        val y = -size.height*.36f*kotlin.math.cos(angle)
                        rotate(drift*360f) { drawCircle(wash,r,c) }
                        translate(x,y) { drawCircle(right,r*.71f,c,pulse()) }
                        translate(-x,-y) { drawCircle(left,r*.71f,c,1.8f-pulse()) }
                    }
                })
            }
            PlaybackBackgroundMode.SYSTEM_SOLID -> {
                val solid = if (isSystemInDarkTheme()) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
                Box(modifier = Modifier.fillMaxSize().background(solid))
            }
            PlaybackBackgroundMode.CUSTOM_IMAGE -> {
                // 自定义图片：无图时回退纯色；按「背景图模糊化」设置决定是否模糊
                if (customImagePath != null) {
                    AsyncImage(
                        model = customImagePath,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { scaleX = zoom(); scaleY = scaleX }
                            .then(if (blurCustomImage) Modifier.backdropBlur(40.dp) else Modifier)
                    )
                } else {
                    val solid = if (isSystemInDarkTheme()) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
                    Box(modifier = Modifier.fillMaxSize().background(solid))
                }
            }
        }

        if (visualizerEnabled) LiveSpectrum(visualSource,
            if (normalPlayer && !lyricLayer)
                Modifier.align(androidx.compose.ui.BiasAlignment(0f, .38f)).fillMaxWidth().fillMaxHeight(.43f)
            else Modifier.align(Alignment.Center).fillMaxWidth().fillMaxHeight(.60f),
            artwork = primary to secondary, lyrics = lyricLayer)
    }
}

/**
 * 跳转歌词：一句一句跳，单行居中显示当前句，换句时整句轻微弹出强调
 * （不再逐词蹦出，避免逐词时间对不上）。字体大小 / 阴影 / 对齐读取设置。
 */
@Composable
fun CenteredLyrics(
    lines: List<WordLyricLine>,
    progressMs: Long,
    modifier: Modifier = Modifier,
    fontSize: Int = 16,
    shadowEnabled: Boolean = false,
    alignment: Int = 0,
    caption: String? = null
) {
    val accent = LocalAccentColor.current
    val currentIndex = remember(lines, progressMs) { lines.currentLineIndex(progressMs) }
    val currentLine = lines.getOrNull(currentIndex)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (lines.isEmpty() || currentLine == null) {
            Text(stringResource(R.string.no_lyrics), color = TextSecondary, fontSize = 15.sp)
        } else {
            Column(Modifier.layout { child, bounds ->
                val p = child.measure(bounds.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                val ratio = minOf(1f, bounds.maxHeight.toFloat() / p.height.coerceAtLeast(1))
                layout(p.width, minOf(bounds.maxHeight, p.height)) {
                    p.placeWithLayer(0,0) {
                        transformOrigin = TransformOrigin(.5f,0f)
                        scaleX = ratio
                        scaleY = ratio
                    }
                }
            }, horizontalAlignment = Alignment.CenterHorizontally) {
                // key(currentIndex) 让换句时重启动画：整句从 0.92 弹到 1
                key(currentIndex) {
                    var popped by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { popped = true }
                    val scale = animateFloatAsState(
                        targetValue = if (popped) 1f else 0.92f,
                        animationSpec = if (LowMotion || Illustrated) tween(Style.motion(LowMotion)) else spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "linePop"
                    )
                    Text(
                        text = currentLine.text,
                        color = accent,
                        fontSize = fontSize.sp,
                        fontWeight = themeWeight(FontWeight.Bold),
                        textAlign = lyricTextAlign(alignment),
                        style = androidx.compose.material3.LocalTextStyle.current.copy(lineBreak = LineBreak.Heading,
                            shadow = if (shadowEnabled) Shadow(color = accent.copy(alpha = .6f), blurRadius = 14f) else null),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .graphicsLayer { scaleX = scale.value; scaleY = scaleX }
                    )
                }
                // 副文本（翻译/谐音）：紧贴当前句下方，小一号、弱化颜色
                LyricCaption(caption, fontSize = fontSize, alignment = alignment)
            }
        }
    }
}

/**
 * 滑动歌词（静态展示）：固定居中显示上一句 / 当前句 / 下一句，当前句居中强调，
 * 上下句渐隐（半透明 + 竖向渐变淡出）。歌词本身不随进度滚动，用户也无法拖动。
 */
@Composable
fun ScrollLyrics(
    lines: List<WordLyricLine>,
    progressMs: Long,
    modifier: Modifier = Modifier,
    fontSize: Int = 16,
    lineSpacing: Float = 1.5f,
    shadowEnabled: Boolean = false,
    alignment: Int = 0,
    style: LyricScrollStyle = LyricScrollStyle.FLAT,
    caption: String? = null
) {
    if(lines.isEmpty()) Box(modifier,contentAlignment=Alignment.Center) {
        Text(androidx.compose.ui.res.stringResource(com.asmrhelper.R.string.no_lyrics),color=TextSecondary)
    } else com.asmrhelper.ui.play.LyricWheel(lines,progressMs,modifier,fontSize,lineSpacing,alignment,style,
        activeCaption=caption,shadow=shadowEnabled)
}

@Composable
private fun LyricCaption(caption: String?, fontSize: Int, alignment: Int) {
    if (caption.isNullOrBlank()) return
    Text(
        text = caption,
        color = TextSecondary.copy(alpha = 0.85f),
        fontSize = (fontSize - 3).coerceAtLeast(10).sp,
        fontWeight = FontWeight.Normal,
        textAlign = lyricTextAlign(alignment),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 2.dp)
    )
}

private fun lyricTextAlign(alignment: Int): TextAlign = when (alignment) {
    1 -> TextAlign.Left
    2 -> TextAlign.Right
    else -> TextAlign.Center
}

/**
 * 底部悬浮命令条（半透明磨砂质感）：
 * 折叠时只有歌名的小胶囊；点一下弹性展开成完整控制条（歌名+作者+进度+上一曲/播放/下一曲/更多），
 * 再点收起，展开后约 3 秒无操作自动收起。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoliaCommandBar(
    title: String,
    artist: String?,
    isPlaying: Boolean,
    progress: Float,
    durationMs: Long,
    isFavorite: Boolean,
    loopMode: LoopMode,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onCycleLoopMode: () -> Unit,
    modifier: Modifier = Modifier,
    onBluetoothDevices: () -> Unit = {},
    onMore: () -> Unit,
    holdOpen: Boolean,
    reveal: Int,
    onAddToPlaylist: (() -> Unit)? = null,
    onToggleMusicStyle: (() -> Unit)? = null,
    timerActive: Boolean = false,
    timerRemainingMs: Long = 0L,
    artwork: Any? = null,
) {
    val accent = LocalAccentColor.current
    val loopIcon = when (loopMode) {
        LoopMode.NONE -> Icons.Filled.Stop
        LoopMode.SINGLE -> Icons.Filled.RepeatOne
        LoopMode.LIST -> Icons.Filled.Repeat
        LoopMode.SHUFFLE -> Icons.Filled.Shuffle
    }
    val loopLabel = stringResource(
        when (loopMode) {
            LoopMode.NONE -> R.string.settings_loop_none
            LoopMode.SINGLE -> R.string.settings_loop_single
            LoopMode.LIST -> R.string.settings_loop_list
            LoopMode.SHUFFLE -> R.string.settings_loop_shuffle
        }
    )
    var expanded by remember { mutableStateOf(false) }
    var dragValue by remember { mutableStateOf<Float?>(null) }
    var interactionTick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val shownValue = dragValue ?: progress.coerceIn(0f, 1f)

    val timeout = com.asmrhelper.ui.studio.LocalStudio.current.collapseSeconds
    var touching by remember { mutableStateOf(false) }
    val spring = remember { Animatable(0f) }
    var fraction by remember { mutableFloatStateOf(0f) }
    var releaseSpeed by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var direction by remember { androidx.compose.runtime.mutableIntStateOf(1) }
    val quiet = LowMotion
    val density = LocalDensity.current
    val ios = Ios
    val travel = with(density) { 166.dp.toPx() }
    val amount = { if (dragging) fraction else spring.value }
    val hasHeight by remember { androidx.compose.runtime.derivedStateOf { spring.value > .001f } }
    LaunchedEffect(reveal) {
        if (reveal > 0) {
            expanded = true
            interactionTick++
        }
    }
    LaunchedEffect(expanded, dragging, quiet) {
        if (dragging) return@LaunchedEffect
        val target = if (expanded) 1f else 0f
        if (quiet) spring.snapTo(target) else {
            val velocity = releaseSpeed
            releaseSpeed = 0f
            spring.animateTo(target, androidx.compose.animation.core.spring(if(ios) .68f else .74f, if(ios) 365f else 410f), initialVelocity = velocity)
        }
    }
    LaunchedEffect(expanded, interactionTick, dragValue != null, touching, timeout, holdOpen, dragging) {
        if (expanded && !holdOpen && !dragging && !touching && dragValue == null && timeout > 0) {
            delay(timeout * 1000L)
            expanded = false
        }
    }
    val motion = Modifier.layout { child, bounds ->
        val width = (bounds.maxWidth * (.68f + .32f * amount().coerceIn(0f,1f))).roundToInt()
        val p = child.measure(bounds.copy(minWidth = width, maxWidth = width))
        layout(bounds.maxWidth, p.height) { p.placeRelative((bounds.maxWidth - p.width)/2,0) }
    }.graphicsLayer {
        val value = amount()
        translationY = (value.coerceIn(0f,1f) - value) * travel
        scaleX = if (!quiet && touching) .992f else 1f
    }.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            touching = true
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                } while (event.changes.any { it.pressed })
            } finally {
                touching = false
                interactionTick++
            }
        }
    }

    // 磨砂玻璃：半透明渐变底 + 细高光描边，透过它看到已模糊的背景 → 磨砂质感
    Surface(
        modifier = modifier.then(motion).then(if (ios) Modifier.panel(34.dp,control=true) else Modifier.panel()),
        shape = themeShape(if (ios) 34.dp else 24.dp),
        color = Color.Transparent,
        border = if (ios) null else HairlineBorder
    ) {
        Box(
            modifier = Modifier.background(if (ios || Illustrated) Color.Transparent else if (Soft) LocalThemeColors.current.surface else GlassSurface)
        ) {
            Column {
                // 标题行始终显示：折叠时只有歌名，点按整条切换
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .draggable(rememberDraggableState { dy ->
                            fraction = (fraction - dy / travel).coerceIn(-.085f,1.085f)
                        }, Orientation.Vertical, onDragStarted = {
                            fraction = spring.value
                            dragging = true
                            spring.stop()
                        }, onDragStopped = { velocity ->
                            releaseSpeed = (-velocity / travel).coerceIn(-6f,6f)
                            expanded = expandIsland(fraction, releaseSpeed)
                            spring.snapTo(fraction)
                            dragging = false
                            interactionTick++
                        })
                        .clickable { interactionTick++; expanded = !expanded }
                        .padding(horizontal = if (ios) 12.dp else 18.dp, vertical = if (ios) 9.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (ios && artwork!=null) {
                        AsyncImage(artwork,null,modifier=Modifier.size(32.dp).clip(CircleShape),
                            contentScale=ContentScale.Crop)
                        Spacer(Modifier.width(9.dp))
                    }
                    AnimatedContent(title, modifier = Modifier.weight(1f), label = "capsuleTitle",
                        transitionSpec = {
                            val ms = if (quiet) 0 else 170
                            (slideInHorizontally(tween(ms)) { it * direction / 4 } + fadeIn(tween(ms))) togetherWith
                                (slideOutHorizontally(tween(ms)) { -it * direction / 4 } + fadeOut(tween(ms)))
                        }) { name ->
                        Text(name, color = TextPrimary, fontSize = if (expanded) 16.sp else 14.sp,
                            fontWeight = if (expanded) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (timerActive) {
                        val min = timerRemainingMs / 60000
                        val sec = (timerRemainingMs % 60000) / 1000
                        Text(
                            text = "%02d:%02d".format(min, sec),
                            color = accent,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                    if (ios && !expanded) {
                        IconButton(onClick = { interactionTick++;onPlayPause() },modifier=Modifier.size(40.dp)) {
                            TransportGlyph(isPlaying,stringResource(if(isPlaying) R.string.play_pause else R.string.play_play),
                                TextPrimary,Modifier.size(21.dp))
                        }
                    } else Text("▴", color = TextSecondary, fontSize = 12.sp,
                        modifier = Modifier.graphicsLayer { rotationZ = amount() * 180f })
                }
                // Measure the controls at their natural width, reveal them from the top.
                // The title row stays under the finger even when reversing a spring.
                if (dragging || expanded || hasHeight) {
                    Column(Modifier.clipToBounds().layout { child, bounds ->
                        val p = child.measure(bounds.copy(minHeight = 0))
                        val shown = (p.height * amount().coerceIn(0f,1f)).roundToInt()
                        layout(p.width, shown) { p.placeRelative(0,0) }
                    }.graphicsLayer { alpha = ((amount() - .25f) / .75f).coerceIn(0f,1f) }
                        .verticalScroll(rememberScrollState())
                        .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)) {
                        if (artist?.isNotBlank() == true) {
                            Text(
                                text = artist,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Slider(
                            value = shownValue,
                            scrubbing = dragValue != null,
                            onValueChange = { interactionTick++; dragValue = it },
                            onValueChangeFinished = {
                                interactionTick++
                                dragValue?.let { onSeek(com.asmrhelper.ui.play.seekTimestamp(it, durationMs)) }
                                dragValue = null
                            },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = DarkSurfaceVariant.copy(alpha = 0.6f)
                            ),
                            thumb = {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            brush = Brush.radialGradient(
                                                colors = listOf(accent.copy(alpha = 0.30f), Color.Transparent)
                                            ),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        Modifier
                                            .size(10.dp)
                                            .background(Color.White, CircleShape)
                                    )
                                }
                            },
                            track = { sliderState ->
                                SliderDefaults.Track(
                                    sliderState = sliderState,
                                    modifier = Modifier.height(2.dp),
                                    colors = SliderDefaults.colors(
                                        thumbColor = accent,
                                        activeTrackColor = accent,
                                        inactiveTrackColor = DarkSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                )
                            }
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            IconButton(onClick = { direction = -1; interactionTick++; onPrevious() }) {
                                Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.play_prev_track), tint = TextPrimary)
                            }
                            IconButton(onClick = { interactionTick++; onPlayPause() }, modifier = Modifier.weight(1f)) {
                                TransportGlyph(isPlaying, stringResource(if (isPlaying) R.string.play_pause else R.string.play_play), TextPrimary, Modifier.size(40.dp))
                            }
                            IconButton(onClick = { direction = 1; interactionTick++; onNext() }) {
                                Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.play_next_track), tint = TextPrimary)
                            }
                            IconButton(onClick = { interactionTick++; onMore() }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more), tint = TextSecondary)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            IconButton(onClick = { interactionTick++; onToggleFavorite() }) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = stringResource(if (isFavorite) R.string.library_remove_favorite else R.string.library_add_favorite),
                                    tint = if (isFavorite) accent else TextSecondary
                                )
                            }
                            if (onAddToPlaylist != null) {
                                IconButton(onClick = { interactionTick++; onAddToPlaylist() }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                        contentDescription = stringResource(R.string.menu_playlist),
                                        tint = TextSecondary
                                    )
                                }
                            }
                            if (onToggleMusicStyle != null) {
                                IconButton(onClick = { interactionTick++; onToggleMusicStyle() }) {
                                    Icon(
                                        imageVector = Icons.Filled.SwapVert,
                                        contentDescription = stringResource(R.string.play_toggle_style),
                                        tint = TextSecondary
                                    )
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Row(
                                modifier = Modifier
                                    .then(if (Ios) Modifier.appleClickable { interactionTick++; onCycleLoopMode() }
                                        else Modifier.clickable { interactionTick++; onCycleLoopMode() })
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(loopIcon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(loopLabel, color = TextSecondary, fontSize = 12.sp)
                            }
                            // 蓝牙设备入口：显示当前连接的耳机/音响
                            IconButton(onClick = { interactionTick++; onBluetoothDevices() }) {
                                Icon(Icons.Filled.Bluetooth, contentDescription = stringResource(R.string.menu_bluetooth_devices), tint = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

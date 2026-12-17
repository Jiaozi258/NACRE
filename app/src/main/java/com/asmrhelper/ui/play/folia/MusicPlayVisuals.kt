package com.asmrhelper.ui.play.folia

import androidx.compose.foundation.gestures.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FiniteAnimationSpec
import com.asmrhelper.ui.theme.*
import com.asmrhelper.ui.components.AppSlider as Slider
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.IntSize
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
    // 次调做红蓝交换（而非同色加深），保证双色调永不塌成纯色
    val fallbackSecondary = Duotone.swapRedBlue(fallbackPrimary)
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
    mode: PlaybackBackgroundMode = PlaybackBackgroundMode.BLURRED_COVER,
    modifier: Modifier = Modifier,
    visualizerEnabled: Boolean = true,
    contrastMode: Boolean = false,
    coverFilePath: String? = null,
    customImagePath: String? = null,
    existingArt: Any? = null,
    lyricLayer: Boolean = false,
    normalPlayer: Boolean = false,
    palette: Pair<Color, Color>? = null,
    blurCustomImage: Boolean = false
) {
    // 封面源统一：在线 coverUrl 优先，否则本地文件的内嵌图（保证背景模糊图与真实封面一致）
    val embeddedArt = rememberEmbeddedArt(coverFilePath)
    val coverModel: Any? = existingArt ?: coverUrl?.takeIf { it.isNotBlank() } ?: embeddedArt
    val (primary, secondary) = palette ?: rememberPlaybackColors(coverModel, contrastMode)

    val transition = rememberInfiniteTransition(label = "coverBg")
    val scale by if (LowMotion) remember { mutableStateOf(1f) } else transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "coverScale"
    )
    // 空闲也流动：一条横移的高光带 + 次色呼吸，无 FFT 数据时背景依旧有动感
    val drift by if (LowMotion) remember { mutableStateOf(0.5f) } else transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flowDrift"
    )
    val breathe by if (LowMotion) remember { mutableStateOf(1f) } else transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    Box(modifier = modifier.clipToBounds()) {
        val plain = Styled && LocalAppearance.current.musicBase
        if (plain) Box(Modifier.fillMaxSize().sceneBackdrop(beat=bassMotion(visualSource)))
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
                                .graphicsLayer { scaleX = scale; scaleY = scale }
                                .blur(40.dp)
                                .alpha(0.62f)
                        )
                    }
                    // 双色调渐变（真实主/次色，降低覆盖度让封面透出来）
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        primary.copy(alpha = 0.58f),
                                        secondary.copy(alpha = 0.35f * breathe),
                                        primary.copy(alpha = 0.50f)
                                    )
                                )
                            )
                    )
                }
            }
            // 双色流动：无封面，主/次色色场 + 游走柔光斑 + 斜向高光带，流动更明显
            PlaybackBackgroundMode.FOLIA_DUOTONE -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // 主/次色随 drift 左右推移的三段渐变，色场本身也在动
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(primary, secondary, primary),
                            start = Offset(w * drift * 0.7f, 0f),
                            end = Offset(w * (0.6f + 0.7f * drift), h)
                        ),
                        size = Size(w, h)
                    )
                    // 两团游走柔光：更大、更亮、沿对角移动
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(secondary.copy(alpha = 0.9f), Color.Transparent),
                            center = Offset(w * (0.1f + 0.8f * drift), h * (0.15f + 0.35f * drift)),
                            radius = w * 1.1f
                        ),
                        size = Size(w, h)
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = 0.55f * (0.4f + 0.6f * breathe)), Color.Transparent),
                            center = Offset(w * (0.9f - 0.8f * drift), h * (0.85f - 0.35f * drift)),
                            radius = w * 1.15f
                        ),
                        size = Size(w, h)
                    )
                    // 斜向高光带扫过画面，强化"流动感"
                    val sweep = drift * w * 1.8f - w * 0.4f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent),
                            start = Offset(sweep, 0f),
                            end = Offset(sweep + w * 0.7f, h)
                        ),
                        size = Size(w, h)
                    )
                }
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
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .then(if (blurCustomImage) Modifier.blur(40.dp) else Modifier)
                    )
                    // 暗色遮罩保证前景歌词/文字可读
                    if (!Illustrated) Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f))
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
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // key(currentIndex) 让换句时重启动画：整句从 0.92 弹到 1
                key(currentIndex) {
                    var popped by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { popped = true }
                    val scale by animateFloatAsState(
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
                        style = if (shadowEnabled) TextStyle(
                            shadow = Shadow(color = accent.copy(alpha = 0.6f), blurRadius = 14f)
                        ) else TextStyle(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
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
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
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
    onBluetoothDevices: () -> Unit = {},
    onMore: () -> Unit,
    onAddToPlaylist: (() -> Unit)? = null,
    onToggleMusicStyle: (() -> Unit)? = null,
    timerActive: Boolean = false,
    timerRemainingMs: Long = 0L,
    modifier: Modifier = Modifier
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
    var interactionTick by remember { mutableStateOf(0) }
    val shownValue = dragValue ?: progress.coerceIn(0f, 1f)

    val timeout = com.asmrhelper.ui.studio.LocalStudio.current.collapseSeconds
    var touching by remember { mutableStateOf(false) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var direction by remember { mutableStateOf(1) }
    val quiet = LowMotion
    val density = LocalDensity.current
    val threshold = with(density) { 30.dp.toPx() }
    val offset by animateFloatAsState(dragY, if (quiet || dragging) androidx.compose.animation.core.snap()
        else spring(.68f, 480f), label = "capsuleDrag")
    LaunchedEffect(expanded, interactionTick, dragValue != null, touching, timeout) {
        if (expanded && !touching && dragValue == null && timeout > 0) {
            delay(timeout * 1000L)
            expanded = false
        }
    }
    val springSpec = spring<IntSize>(dampingRatio = .72f, stiffness = 500f)
    val motion = Modifier.graphicsLayer {
        translationY = offset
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
        modifier = modifier.then(motion).panel(),
        shape = themeShape(24.dp),
        color = Color.Transparent,
        border = HairlineBorder
    ) {
        Box(
            modifier = Modifier.background(if (Illustrated) Color.Transparent else if (Soft) Pearl else GlassSurface)
        ) {
            Column {
                // 标题行始终显示：折叠时只有歌名，点按整条切换
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .draggable(rememberDraggableState { dy ->
                            dragY = (dragY + dy).coerceIn(-threshold * 2, threshold * 2)
                        }, Orientation.Vertical, onDragStarted = { dragging = true },
                            onDragStopped = { velocity ->
                                val projected = dragY + velocity * .08f
                                if (kotlin.math.abs(projected) >= threshold) expanded = projected < 0
                                dragging = false
                                dragY = 0f
                            })
                        .clickable { interactionTick++; expanded = !expanded }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                    Text(if (expanded) "▾" else "▴", color = TextSecondary, fontSize = 12.sp)
                }
                // 展开区：弹性展开/收缩
                AnimatedVisibility(
                    visible = expanded,
                    enter = if (LowMotion) androidx.compose.animation.EnterTransition.None else expandVertically(animationSpec = springSpec) + fadeIn(),
                    exit = if (LowMotion) androidx.compose.animation.ExitTransition.None else shrinkVertically(animationSpec = springSpec) + fadeOut()
                ) {
                    Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp)) {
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
                            onValueChange = { interactionTick++; dragValue = it },
                            onValueChangeFinished = {
                                interactionTick++
                                dragValue?.let { onSeek((it * durationMs).toLong()) }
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
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) stringResource(R.string.play_pause) else stringResource(R.string.play_play),
                                    tint = TextPrimary,
                                    modifier = Modifier.size(40.dp)
                                )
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
                                    .clickable { interactionTick++; onCycleLoopMode() }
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

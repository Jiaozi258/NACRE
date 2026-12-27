package com.asmrhelper.ui.play

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil.compose.AsyncImage
import com.asmrhelper.ui.theme.*
import com.asmrhelper.util.*
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

@Stable
internal class StageSettings(private val prefs: android.content.SharedPreferences) {
    private val stored = prefs.getString("stage", null)
    var style by mutableStateOf(Performance.restore(stored))
    var jumpFallback by mutableStateOf(prefs.getBoolean("fallbackJump",false) ||
        (stored != null && stored != style.name))
    var words by mutableStateOf(prefs.getBoolean("highlight",true))
    var motion by mutableFloatStateOf(prefs.getFloat("motion",.84f).coerceIn(0f,1f))
    var depth by mutableFloatStateOf(prefs.getFloat("depth",.65f).coerceIn(0f,1f))
    var open by mutableStateOf(false)
    fun save() {
        prefs.edit().putString("stage",style.name).putBoolean("fallbackJump",jumpFallback).putBoolean("highlight",words)
            .putFloat("motion",motion).putFloat("depth",depth).apply()
    }
}

@Composable
internal fun rememberStageSettings(): StageSettings {
    val context = LocalContext.current
    return remember(context) { StageSettings(context.getSharedPreferences("lyric_performance",0)) }
}

@Composable
internal fun StageControls(settings: StageSettings, background: () -> Unit, subtitles: () -> Unit) {
    val en = LocalConfiguration.current.locales[0].language != "zh"
    val current = settings.style
    val accent = LocalAccentColor.current
    BackHandler(enabled = settings.open) { settings.open = false }
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxWidth().padding(bottom=12.dp).clip(RoundedCornerShape(22.dp))
        .then(if (Ios) Modifier.iosGlass(22.dp, opaque = true) else Modifier.background(FrostedSurface))
        .heightIn(max=265.dp)
        .verticalScroll(scroll).padding(horizontal=14.dp, vertical=6.dp)) {
        Box(Modifier.fillMaxWidth().height(19.dp).pointerInput(scroll) {
            var pull = 0f
            detectVerticalDragGestures(
                onDragStart = { pull = 0f },
                onDragEnd = { if (pull > 36.dp.toPx()) settings.open = false }
            ) { change, delta ->
                if (scroll.value == 0 && delta > 0) {
                    change.consume()
                    pull += delta
                } else pull = 0f
            }
        }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(32.dp,3.dp).background(TextSecondary.copy(.45f), RoundedCornerShape(2.dp)))
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Text(current.label(en), Modifier.weight(1f),color=TextPrimary,fontSize=17.sp)
            TextButton(onClick=background) { Text(if(en) "Backdrop" else "背景") }
            TextButton(onClick=subtitles) { Text(if(en) "Captions" else "字幕") }
            TextButton(onClick={ settings.open=false }) { Text(if(en) "Done" else "完成") }
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Performance.entries.chunked(3).forEach { row ->
                Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    row.forEach { style ->
                        val selected = current == style
                        Text(style.label(en), color=if(selected) accent else TextPrimary, fontSize=13.sp,
                            textAlign=TextAlign.Center,modifier=Modifier.weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .then(if (Ios) Modifier.iosGlass(12.dp, inset = !selected, main = selected)
                                    else Modifier.background(if(selected) accent.copy(.17f) else DarkSurfaceVariant))
                                .clickable { settings.style=style; settings.save() }.padding(vertical=10.dp))
                    }
                }
            }
        }
        Text(if(en) current.hint else current.description,Modifier.padding(top=7.dp),color=TextSecondary,fontSize=12.sp)
        if(current != Performance.ORIGINAL) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(if(en) "Words" else "逐字",color=TextPrimary,fontSize=12.sp)
                val toggle: (Boolean) -> Unit = { settings.words=it;settings.save() }
                if (Ios) com.asmrhelper.ui.components.AppSwitch(settings.words,toggle,Modifier.padding(horizontal=6.dp))
                else Switch(settings.words,toggle,Modifier.padding(horizontal=6.dp))
                Text(if(current==Performance.DEPTH) {
                    if(en) "Blur" else "景深"
                } else if(en) "Motion" else "动感",color=TextPrimary,fontSize=12.sp)
                val amount = if(current==Performance.DEPTH) settings.depth else settings.motion
                val adjust: (Float) -> Unit = { if(current==Performance.DEPTH) settings.depth=it else settings.motion=it }
                if (Ios) com.asmrhelper.ui.components.AppSlider(amount,adjust,
                    modifier=Modifier.weight(1f),onValueChangeFinished=settings::save)
                else Slider(amount,adjust,modifier=Modifier.weight(1f),onValueChangeFinished=settings::save)
            }
        }
    }
}

@Composable
private fun playbackClock(position: Long, offset: Long, playing: Boolean, speed: Float): LongState {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val clock = remember { StageClock() }
    val time = remember { mutableLongStateOf(position + offset) }
    LaunchedEffect(position, playing, speed, offset) {
        val now = SystemClock.elapsedRealtime()
        clock.sample(position, now, playing, speed)
        time.longValue = clock.positionAt(now) + offset
    }
    LaunchedEffect(lifecycle, playing, offset) {
        if (playing) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) withFrameNanos {
                time.longValue = clock.positionAt(SystemClock.elapsedRealtime()) + offset
            }
        }
    }
    return time
}

@Composable
private fun Interlude(time: LongState, until: Long, quiet: Boolean) {
    val ink = LocalAccentColor.current
    Canvas(Modifier.size(64.dp, 30.dp)) {
        val left = until - time.longValue
        val fade = (left / 420f).coerceIn(0f,1f)
        repeat(3) { i ->
            val pulse = if (quiet) .7f else .58f + .42f * kotlin.math.cos(left * .0045f + i * 1.05f)
            drawCircle(ink, (2.3f + pulse * 1.1f).dp.toPx(),
                center.copy(x = center.x + (i-1) * 15.dp.toPx()), alpha = (.32f + .68f * pulse) * fade)
        }
    }
}

@Composable
internal fun PerformanceStage(
    settings: StageSettings, vm: PlayViewModel, lines: List<WordLyricLine>, position: Long, offset: Long,
    playing: Boolean, speed: Float, fontSize: Int, spacing: Float, shadow: Boolean, alignment: Int,
    captions: List<WordLyricLine>, cover: Any?, modifier: Modifier, mode: LyricMode, scroll: LyricScrollStyle,
    title: String, artist: String, duration: Long, tint: Color, onBlank: () -> Unit, seek: (Long) -> Unit
) {
    val quiet = LowMotion
    val time = playbackClock(position, offset, playing && !quiet, speed)
    val index by remember(lines,time) { derivedStateOf { stageLine(lines,time.longValue) } }
    val gap by remember(lines,time) { derivedStateOf {
        val now = time.longValue
        gapUntil(lines,stageLine(lines,now),now)
    } }
    val caption = captions.getOrNull(index)?.text
    val motion = if (quiet) 0f else settings.motion
    val words = settings.words
    androidx.compose.animation.Crossfade(settings.style, modifier,
        animationSpec = androidx.compose.animation.core.tween(if (quiet) 0 else 195),
        label = "lyricStyle") { style ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val pauseUntil = gap
            if (pauseUntil != null && style != Performance.CLOCK && style != Performance.POSTER) {
                Interlude(time, pauseUntil, quiet)
            } else when (style) {
                Performance.ORIGINAL -> if (mode == LyricMode.SCROLL) {
                    LyricWheel(lines, lines[index].startMs, Modifier.fillMaxSize(), fontSize, spacing,
                        alignment, scroll, captions = captions, shadow = shadow)
                } else {
                    com.asmrhelper.ui.play.folia.CenteredLyrics(lines, lines[index].startMs,
                        Modifier.fillMaxSize(), fontSize, shadow, alignment, caption)
                }
                Performance.DEPTH -> LyricWheel(lines,lines[index].startMs,Modifier.fillMaxSize(),
                    fontSize,spacing,alignment,LyricScrollStyle.FLAT, captions = captions,
                    onSeek=seek, onExit=onBlank, shadow=shadow, depth=settings.depth,
                    wordClock=if(words) time else null)
                else -> DrawStage(style,vm,lines,index,captions,time,motion,words,fontSize,
                    spacing,alignment,shadow,cover,title,artist,duration,offset,tint,playing,pauseUntil,seek)
            }
        }
    }
}

@Composable
private fun DrawStage(
    style: Performance, vm: PlayViewModel, lines: List<WordLyricLine>, index: Int,
    captions: List<WordLyricLine>, time: LongState, motion: Float, words: Boolean, fontSize: Int,
    spacing: Float, alignment: Int, shadow: Boolean, cover: Any?, title: String, artist: String,
    duration: Long, offset: Long, tint: Color, playing: Boolean, gap: Long?, seek: (Long) -> Unit
) {
    val color = TextPrimary
    val accent = LocalAccentColor.current
    val density = LocalDensity.current
    val resolver = androidx.compose.ui.platform.LocalFontFamilyResolver.current
    val family = androidx.compose.material3.MaterialTheme.typography.bodyLarge.fontFamily
    val face = resolver.resolve(family).value as android.graphics.Typeface
    val bold = resolver.resolve(family, androidx.compose.ui.text.font.FontWeight.Bold).value as android.graphics.Typeface
    var preview by remember(lines) { mutableIntStateOf(-1) }
    val current by rememberUpdatedState(index)
    val selected = if (preview < 0) index else preview
    val onSeek by rememberUpdatedState(seek)
    val gesture = if (style != Performance.CLOCK) Modifier else Modifier.pointerInput(lines) {
        var amount = 0f
        var anchor = 0
        detectVerticalDragGestures(onDragStart = {
            anchor = current
            preview = anchor
            amount = 0f
        }, onDragCancel = { preview = -1 }, onDragEnd = {
            if (preview >= 0 && preview != anchor) onSeek(lines[preview].startMs)
            preview = -1
        }) { change, delta ->
            change.consume()
            amount -= delta
            preview = (anchor + (amount / 42.dp.toPx()).roundToInt()).coerceIn(lines.indices)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().then(gesture)) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        if (width < 2 || height < 2) return@BoxWithConstraints
        val line = lines[selected]
        val caption = captions.getOrNull(selected)?.text.orEmpty()
        val drawing = remember(style,lines,selected,width,height,fontSize,spacing,alignment,color,accent,
            shadow,density,caption,title,artist,tint,face,bold) {
            StageDrawing(style,lines,selected,width.toFloat(),height.toFloat(),with(density){fontSize.sp.toPx()},
                spacing,alignment,color.toArgb(),accent.toArgb(),shadow,caption,title,artist,tint.toArgb(),face,bold)
        }
        if (style == Performance.CLOCK || style == Performance.POSTER) {
            val dial = style == Performance.CLOCK
            val side = with(density) { drawing.coverSize.toDp() }
            Box(Modifier.align(Alignment.Center)
                .offset { IntOffset((drawing.coverX - width*.5f).roundToInt(),(drawing.coverY - height*.5f).roundToInt()) }
                .size(side).clip(if(dial) CircleShape else RoundedCornerShape(10.dp)).background(accent.copy(.14f)),
                contentAlignment=Alignment.Center) {
                if (cover != null) AsyncImage(cover,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                else Text("NACRE",color=accent, fontSize=12.sp)
            }
        }
        val resting = gap != null && preview < 0
        Canvas(Modifier.fillMaxSize().semantics { if (!resting) contentDescription=line.text }) {
            val bands = if (style==Performance.POSTER && playing && motion>0f) vm.meterFrames.value?.columns else null
            val now = if (preview < 0) time.longValue else line.startMs
            drawing.draw(drawContext.canvas.nativeCanvas,now,motion,words,bands,
                (now-offset).coerceAtLeast(0),duration,resting,preview >= 0)
        }
        if (resting) Box(Modifier.align(Alignment.Center).offset {
            IntOffset((drawing.textX-width*.5f).roundToInt(),(drawing.textY-height*.5f).roundToInt())
        }) { Interlude(time, gap!!, motion == 0f) }
    }
}

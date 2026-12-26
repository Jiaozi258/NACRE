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
    var style by mutableStateOf(Performance.restore(prefs.getString("stage", null)))
    var words by mutableStateOf(prefs.getBoolean("highlight",true))
    var motion by mutableFloatStateOf(prefs.getFloat("motion",.84f).coerceIn(0f,1f))
    var depth by mutableFloatStateOf(prefs.getFloat("depth",.65f).coerceIn(0f,1f))
    var open by mutableStateOf(false)
    fun save() {
        prefs.edit().putString("stage",style.name).putBoolean("highlight",words)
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
    BackHandler { settings.open = false }
    Column(Modifier.fillMaxWidth().padding(bottom=12.dp).clip(RoundedCornerShape(22.dp))
        .background(FrostedSurface).heightIn(max=245.dp).verticalScroll(rememberScrollState()).padding(12.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Text(current.label(en), Modifier.weight(1f),color=TextPrimary,fontSize=17.sp)
            TextButton(onClick=background) { Text(if(en) "Backdrop" else "背景") }
            TextButton(onClick=subtitles) { Text(if(en) "Captions" else "字幕") }
            TextButton(onClick={ settings.open=false }) { Text(if(en) "Done" else "完成") }
        }
        Column(Modifier.horizontalScroll(rememberScrollState()), verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Performance.entries.chunked(5).forEach { row ->
                Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    row.forEach { style ->
                        val selected = current == style
                        Text(style.label(en), color=if(selected) accent else TextPrimary, fontSize=13.sp,
                            textAlign=TextAlign.Center,modifier=Modifier.width(if(en) 89.dp else 54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if(selected) accent.copy(.17f) else DarkSurfaceVariant)
                                .clickable { settings.style=style; settings.save() }.padding(vertical=10.dp))
                    }
                }
            }
        }
        Text(if(en) current.hint else current.description,Modifier.padding(top=7.dp),color=TextSecondary,fontSize=12.sp)
        if(current != Performance.ORIGINAL && current != Performance.STILL) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(if(en) "Words" else "逐字",color=TextPrimary,fontSize=12.sp)
                Switch(settings.words, { settings.words=it;settings.save() },Modifier.padding(horizontal=6.dp))
                Text(if(current==Performance.DEPTH) {
                    if(en) "Blur" else "景深"
                } else if(en) "Motion" else "动感",color=TextPrimary,fontSize=12.sp)
                Slider(if(current==Performance.DEPTH) settings.depth else settings.motion,
                    { if(current==Performance.DEPTH) settings.depth=it else settings.motion=it },
                    modifier=Modifier.weight(1f), onValueChangeFinished=settings::save)
            }
        }
    }
}

@Composable
private fun playbackClock(position: Long, playing: Boolean, speed: Float, smooth: Boolean): LongState {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val clock = remember { StageClock() }
    val time = remember { mutableLongStateOf(position) }
    LaunchedEffect(position,playing,speed,smooth) {
        val now = SystemClock.elapsedRealtime()
        clock.sample(position,now,playing && smooth,speed)
        time.longValue = clock.positionAt(now)
    }
    LaunchedEffect(lifecycle,playing,smooth) {
        if (playing && smooth) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = 0L
            while (isActive) withFrameNanos { frame ->
                if (frame-last >= 15_000_000L) {
                    last = frame
                    time.longValue = clock.positionAt(SystemClock.elapsedRealtime())
                }
            }
        }
    }
    return time
}

@Composable
internal fun PerformanceStage(
    settings: StageSettings, vm: PlayViewModel, lines: List<WordLyricLine>, position: Long,
    playing: Boolean, speed: Float, fontSize: Int, spacing: Float, shadow: Boolean, alignment: Int,
    captions: List<WordLyricLine>, cover: Any?, modifier: Modifier, seek: (Long) -> Unit
) {
    val style = settings.style
    val quiet = LowMotion || style == Performance.STILL
    val motion = if(quiet) 0f else settings.motion
    val words = settings.words && style != Performance.STILL
    val time = playbackClock(position,playing,speed,!quiet && (words || (style != Performance.DEPTH && motion>0f)))
    val index by remember(lines,time) { derivedStateOf { stageLine(lines,time.longValue) } }
    val caption = remember(index,lines,captions) { captions.captionFor(lines[index]) }
    if (style == Performance.DEPTH) {
        LyricWheel(lines,lines[index].startMs,modifier,fontSize,spacing,alignment,LyricScrollStyle.FLAT,
            activeCaption=caption,onSeek=seek,shadow=shadow,depth=settings.depth,wordClock=if(words) time else null)
        return
    }
    val color = TextPrimary
    val accent = LocalAccentColor.current
    val density = LocalDensity.current
    var drag by remember(index,style) { mutableIntStateOf(0) }
    val selected = (index + drag).coerceIn(lines.indices)
    val onSeek by rememberUpdatedState(seek)
    val gesture = if (style != Performance.CLOCK) Modifier else Modifier.pointerInput(lines,index) {
        var amount = 0f
        detectVerticalDragGestures(onDragStart={ amount=0f },onDragCancel={ drag=0 },onDragEnd={
            if (drag != 0) onSeek(lines[(index+drag).coerceIn(lines.indices)].startMs)
            drag=0
        }) { change, delta ->
            change.consume()
            amount -= delta
            drag = (amount / 42.dp.toPx()).roundToInt().coerceIn(-index,lines.lastIndex-index)
        }
    }
    Column(modifier.clipToBounds(), horizontalAlignment=Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clipToBounds().then(gesture)) {
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            if (width < 2 || height < 2) return@BoxWithConstraints
            val line = lines[selected]
            val drawing = remember(style,lines,selected,width,height,fontSize,spacing,alignment,color,accent,shadow,density) {
                StageDrawing(style,lines,selected,width.toFloat(),height.toFloat(),with(density){fontSize.sp.toPx()},
                    spacing,alignment,color.toArgb(),accent.toArgb(),shadow)
            }
            if(style == Performance.CLOCK || style == Performance.POSTER) {
                val clock = style == Performance.CLOCK
                val side = if(clock) minOf(maxWidth*.86f,maxHeight*.65f)*.60f else minOf(maxWidth*.43f,maxHeight*.72f)
                Box(Modifier.align(if(clock) Alignment.Center else Alignment.CenterEnd)
                    .offset(y=if(clock) -maxHeight*.135f else 0.dp).size(side)
                    .clip(if(clock) CircleShape else RoundedCornerShape(7.dp)).background(accent.copy(.14f)),
                    contentAlignment=Alignment.Center) {
                    if (cover != null) AsyncImage(cover,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                    else Text("NACRE",color=accent, fontSize=12.sp)
                }
            }
            Canvas(Modifier.fillMaxSize().semantics { contentDescription=line.text }) {
                val bands = if (style==Performance.POSTER && playing && motion>0f) vm.meterFrames.value?.columns else null
                drawing.draw(drawContext.canvas.nativeCanvas, if(drag==0) time.longValue else line.startMs,
                    motion,words,bands)
            }
        }
        if (!caption.isNullOrBlank() && drag==0) Text(caption,Modifier.fillMaxWidth().padding(bottom=10.dp),
            color=TextSecondary,textAlign=TextAlign.Center,fontSize=(fontSize-4).coerceIn(12,21).sp,maxLines=3)
    }
}

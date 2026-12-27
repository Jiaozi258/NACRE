package com.asmrhelper.ui.play

import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.asmrhelper.R
import com.asmrhelper.ui.theme.*
import com.asmrhelper.util.MusicVisualizerMath
import kotlin.math.*
import kotlinx.coroutines.flow.first

@Composable
internal fun SpectrumPicker() {
    val look = LocalAppearance.current
    val sampleInk = TextPrimary
    val labels = listOf(R.string.viz_mirror, R.string.viz_aurora, R.string.viz_orbit, R.string.viz_dust, R.string.viz_scope, R.string.viz_mountain, R.string.viz_vinyl)
    val accent = LocalAccentColor.current
    val preview = remember { ReactiveInk() }
    val demo = remember { FloatArray(48) { .42f + .23f * sin(it * .36f) + .14f * cos(it * 1.4f) } }
    Text(stringResource(R.string.spectrum_picker), color = TextPrimary, modifier = Modifier.padding(16.dp))
    Text(stringResource(R.string.viz_location), color = TextSecondary, fontSize = 13.sp,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp))
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(labels.size) { i ->
            val chosen = look.spectrumStyle == i
            val shape = themeShape(16.dp)
            Column(Modifier.width(116.dp).clip(shape).background(DarkSurface)
                .border(if (chosen) 2.dp else 1.dp, if (chosen) accent else TextHint.copy(.25f), shape)
                .clickable { look.chooseSpectrum(i) }.padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.fillMaxWidth().height(62.dp)) {
                    if (i==1 || i==3 || i==4) preview.paint(this,i,null,1,1f,accent,sampleInk,true,false)
                    else paintAudio(i, demo, accent, sampleInk, true)
                }
                Text(stringResource(labels[i]), color = if (chosen) accent else TextPrimary, fontSize = 13.sp)
            }
        }
    }
    if (LowMotion) Text(stringResource(R.string.motion_paused), color = TextSecondary,
        fontSize = 13.sp, modifier = Modifier.padding(16.dp))
}

@Composable
internal fun LiveSpectrum(vm: PlayViewModel, modifier: Modifier, compact: Boolean = false, attached: Boolean = false,
    artwork: Pair<Color,Color>? = null, lyrics: Boolean = false) {
    val frame = vm.meterFrames.collectAsStateWithLifecycle()
    val look = LocalAppearance.current
    val options = look.motion
    val mode = look.spectrumStyle
    val variant = when(mode){1->options["weave"];4->options["mirror"];else->0}
    val quiet = LowMotion
    val speed = options["response"]
    val strength = .55f + .30f*options["intensity"]
    val opacity = if(compact) 1f else (.46f + options["visibility"]*.23f)*(if(lyrics) .54f else 1f)
    val theme = LocalAccentColor.current
    val selected = options["viz_color"]
    val accent = if(selected==2 && artwork!=null) artwork.first else if(compact && theme.luminance()<.24f) Color(0xFF60F3FF) else theme
    val second = if(selected==2 && artwork!=null) artwork.second else if(compact) Color.White else if(Illustrated) Style.secondary() else TextPrimary
    val history = remember(mode) { com.asmrhelper.player.SpectrumHistory() }
    val painter = remember { ReactiveInk() }
    val peaks = remember { Array(12) { FloatArray(48) } }
    val levels = remember { FloatArray(48) }
    val phase = remember { floatArrayOf(0f) }
    val revision = remember { mutableIntStateOf(0) }
    val centered = options["spread"]==0 && (mode==0 || mode==5)
    LaunchedEffect(vm,mode,speed,quiet,centered) {
        var step = 0
        snapshotFlow { frame.value }.collect { current ->
            if(current==null) {
                levels.fill(0f)
                peaks.forEach { it.fill(0f) }
                history.clear()
                revision.intValue++
            } else {
                history.update(current,speed)
                for (i in levels.indices) {
                    val band = if (centered) abs(2*i-47) else i
                    val v = if (centered) max(current.columns[band],current.columns[band-1]) else current.columns[band]
                    levels[i] = MusicVisualizerMath.smooth(levels[i],v,.019f+speed*.014f)
                }
                if(mode==5 && step%3==0){
                    for(i in 11 downTo 1) peaks[i-1].copyInto(peaks[i])
                    levels.copyInto(peaks[0])
                }
                if(mode==6 && !quiet)phase[0]=(phase[0]+.03f*(1+history.at(0)))%6.2831855f
                if(!quiet || step%3==0) revision.intValue++
                step++
            }
        }
    }
    Canvas(modifier.clipToBounds().graphicsLayer { alpha = opacity }) {
        revision.intValue
        if (levels.none { it > .002f } && mode!=3 && mode!=4) return@Canvas
        if (mode==1 || mode==3 || mode==4) {
            if (levels.any { it>.002f } || history.at(0, 15f)+history.at(1, 15f)+history.at(2, 15f)>.004f)
                painter.paint(this,mode,history,variant,strength,accent,second,selected==0,quiet)
        } else paintAudio(mode,levels,accent,second,true,peaks,phase[0],attached,strength,selected==0)
    }
}

private fun DrawScope.paintAudio(mode: Int, data: FloatArray, a: Color, b: Color, small: Boolean, history: Array<FloatArray>? = null, phase: Float = 0f, attached: Boolean = false, strength: Float = 1f, native: Boolean = true) {
    val w = size.width
    val h = size.height
    val alpha = if (small) .9f else .52f
    val y = h * if (small) .5f else .68f
    val amp = h * .42f * strength
    val step = w / data.size
    val ink = Brush.horizontalGradient(listOf(a, b, a))
    when (mode) {
        5 -> {
            val layers = if (h < 160) 6 else 12
            for (row in layers - 1 downTo 0) {
                val z = row.toFloat() / layers
                val ridge = history?.get(row) ?: data
                val floor = h * (if (small) .94f - z * .56f else .84f - z * .34f)
                val path = Path()
                for (i in ridge.indices) {
                    val x = w * (.5f + (i / 47f - .5f) * (1f - .38f * z))
                    val yPeak = floor - amp * ridge[(i + if (history == null) row else 0) % 48] *
                        (.54f + .46f * sin(i * .06685f)) * (1f - .28f * z)
                    if (i == 0) path.moveTo(x, yPeak) else path.lineTo(x, yPeak)
                }
                val color = if(native) lerp(Color(0xFFFF49D9), Color(0xFF48F4FF), z) else lerp(a,b,z)
                drawPath(path, color, .16f, style = Stroke(5.dp.toPx()))
                drawPath(path, color, alpha * (1f - .42f * z), style = Stroke(1.2.dp.toPx()))
            }
        }
        6 -> {
            val c = Offset(w / 2, if (small) h / 2 else .42f * h)
            val r = min(w,h) * if(attached) .34f else .29f
            val bass = (data[1] + data[4] + data[8]) / 3
            if(!attached) {
            drawCircle(Color(0xFF10101B), r, c, alpha = if (small) 1f else .45f)
            for (i in 3..10) drawCircle(b, r * i / 10f, c, .24f, style = Stroke(1f))
            drawCircle(a, r * (.24f + bass * .12f), c)
            drawCircle(Color.Black, r * .055f, c)
            drawArc(Color.White.copy(.5f), phase * 57.296f, 46f, false, c - Offset(r, r),
                androidx.compose.ui.geometry.Size(2*r, 2*r), style = Stroke(r * .045f))
            }
            repeat(96) { i ->
                val energy = data[i % data.size]
                val angle = phase * (1 + i % 3 * .25f) + i * 2.39996f
                val radius = r * (1.05f + .22f * energy * strength + .16f * (1f - bass) * (i % 5) / 4)
                drawCircle(lerp(a, b, energy), max(1f, r * (.008f + .022f * energy)),
                    c + Offset(cos(angle), sin(angle)) * radius, alpha)
            }
        }
        0 -> data.forEachIndexed { i, level ->
            val x = step * (i + .5f)
            val height = sqrt(level) * amp
            drawLine(ink, Offset(x, y - height), Offset(x, y + height * .72f),
                min(step * .69f, 6.dp.toPx()), StrokeCap.Round, alpha = alpha)
        }
        2 -> {
            val origin = Offset(w * .5f, if (small) y else h * .42f)
            val radius = min(w,h) * if(attached) .351f else .30f
            repeat(data.size * 2) { i ->
                val theta = PI.toFloat() * i / data.size
                val dir = Offset(sin(theta), -cos(theta))
                val level = data[if (i < data.size) i else 2 * data.size - i - 1]
                drawLine(lerp(a, b, level), origin + dir * radius,
                    origin + dir * (radius * (1.03f + level * .33f * strength)), (radius * .018f).coerceAtLeast(1f),
                    StrokeCap.Round, alpha = alpha)
            }
        }
    }
}

@Composable
internal fun SpectrumEntry(vm: PlayViewModel, modifier: Modifier) {
    var expanded by remember { mutableStateOf(false) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val wave = vm.waveformBytes.collectAsStateWithLifecycle()
    val waiting by remember(wave) { derivedStateOf { wave.value == null } }
    val playing = state.playerState.isPlaying
    TextButton({ expanded = true }, modifier = modifier) {
        Text(stringResource(R.string.viz_expand), color = LocalAccentColor.current)
    }
    if (expanded) Dialog(onDismissRequest = { expanded = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().then(if (Ios) Modifier.pageBackground() else Modifier.background(DarkBackground)).safeDrawingPadding()) {
            TextButton({ expanded = false }) {
                Text(stringResource(R.string.common_back), color = TextPrimary)
            }
            Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF080915)),
                contentAlignment = Alignment.Center) {
                if (waiting || !playing) Text(stringResource(if (playing) R.string.viz_wait else R.string.viz_play),
                    color = Color.White)
                else LiveSpectrum(vm, Modifier.fillMaxSize().padding(12.dp), compact = true)
            }
            SpectrumPicker()
            Spacer(Modifier.height(16.dp))
        }
    }
}

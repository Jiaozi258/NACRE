package com.asmrhelper.ui.settings
import com.asmrhelper.ui.components.MotionIcon as Icon

import kotlin.math.sin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmrhelper.R
import com.asmrhelper.ui.theme.*

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.asmrhelper.ui.components.AppSwitch

@Composable
internal fun StylePicker() {
    val look = LocalAppearance.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
        Text(stringResource(R.string.ui_style), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Spacer(Modifier.height(10.dp))
        ThemeStyle.entries.chunked(2).forEach { pair ->
            Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { style ->
                    val selected = style == look.style
                    var replay by remember(style) { mutableIntStateOf(0) }
                    val pearlNight = style == ThemeStyle.PEARL && ThemeMode.entries[look.motion["pearl_mode"]]
                        .resolveDark(isSystemInDarkTheme())
                    val accent = if (pearlNight) Color(0xFFC0B5FF) else style.accent()
                    val palette = style.colors(if (style == ThemeStyle.PEARL) pearlNight else true)
                    val ink = palette.textPrimary
                    val shape = RoundedCornerShape(style.panelRadius.coerceAtMost(18).dp)
                    Column(Modifier.weight(1f).clip(shape).background(palette.surface)
                        .border(if (selected) 2.dp else 1.dp, if (selected) accent else ink.copy(.18f), shape)
                        .selectable(selected, role = Role.RadioButton) {
                            if (!selected) look.select(style)
                            else if (style.illustrated && !look.reduced) replay++
                        },
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().height(97.dp).then(
                            if (style.illustrated && style != ThemeStyle.VAPOR) Modifier.sceneBackdrop(style, preview = true)
                            else Modifier.background(palette.background))) {
                            if (selected && replay > 0 && !look.reduced) key(replay) { PreviewAccent(style) }
                            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.SkipPrevious, null, Modifier.size(16.dp), ink)
                                val button = when (style) {
                                    ThemeStyle.PEARL -> Modifier.reliefSurface(18.dp, 3.dp, dark = pearlNight)
                                    ThemeStyle.ACID -> Modifier.background(accent)
                                    ThemeStyle.GLASS -> Modifier.background(Color.White.copy(.22f), CircleShape).border(1.dp, Color.White, CircleShape)
                                    else -> Modifier.border(1.dp, accent, CircleShape)
                                }
                                Box(Modifier.size(34.dp).then(button), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.PlayArrow, null, tint = if (style == ThemeStyle.ACID) Color.Black else accent)
                                }
                                Icon(Icons.Filled.SkipNext, null, Modifier.size(16.dp), ink)
                            }
                        }
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (selected) Icon(Icons.Filled.CheckCircle, null, Modifier.size(18.dp), accent)
                            Text(stringResource(style.label), Modifier.padding(horizontal = 4.dp), color = ink, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
        if (look.style.illustrated) Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.scene_motion), Modifier.weight(1f), color = TextPrimary)
            AppSwitch(look.animatedScenes, look::animateScenes)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.ui_motion), Modifier.weight(1f), color = TextPrimary)
            AppSwitch(look.reduced, look::reduce)
        }
    }
}

// Only an explicit second tap in the theme chooser plays this silent, one-shot accent.
@Composable
private fun PreviewAccent(style: ThemeStyle) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(if (style == ThemeStyle.ACID) 420 else 1050, easing = LinearEasing))
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        val opacity = sin(t * Math.PI).toFloat().coerceIn(0f, 1f)
        val w = size.width
        val h = size.height
        when (style) {
            ThemeStyle.GLASS -> repeat(3) { i ->
                drawCircle(Color.White.copy(opacity * .82f), h * (t + i * .13f),
                    Offset(w * .5f, h * .7f), style = Stroke(1.dp.toPx()))
            }
            ThemeStyle.FRESH -> repeat(5) { i ->
                val p = Offset(w * (.14f + i * .18f + .09f * sin(t * 6 + i)), h * (1.25f * t - i * .09f))
                rotate(220f * t + i * 52f, p) {
                    drawOval(Color(0xFF729449).copy(opacity), p, Size(9.dp.toPx(), 4.dp.toPx()))
                }
            }
            ThemeStyle.ACID -> repeat(9) { i ->
                val x = ((t * 6).toInt() * 23 + i * 17) % 100 / 100f
                drawRect((if (i % 2 == 0) style.accent() else Color(0xFFA020F0)).copy(opacity),
                    Offset(x * w, i * h / 10), Size(w * .25f, 2.dp.toPx()))
            }
            ThemeStyle.VAPOR -> repeat(5) { i ->
                val p = Offset(w * (t * 1.3f - i * .05f), h * (.06f + t * .45f - i * .016f))
                drawCircle((if (i < 2) Color.White else style.secondary()).copy(opacity), (5 - i) * .55.dp.toPx(), p)
            }
            else -> Unit
        }
    }
}

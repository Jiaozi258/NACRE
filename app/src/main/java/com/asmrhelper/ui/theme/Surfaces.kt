package com.asmrhelper.ui.theme

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.*

@Composable
internal fun themeShape(radius: Dp = 24.dp) =
    RoundedCornerShape(if (!Ios && Illustrated) minOf(radius, Style.panelRadius.dp) else radius)

@Composable
internal fun Modifier.themeEntrance(sheet: Boolean = false): Modifier {
    val style = Style
    if (Ios) return iosEntrance(sheet)
    if (!style.illustrated || LowMotion) return this
    val progress = remember(style) { Animatable(0f) }
    LaunchedEffect(style) {
        progress.animateTo(1f, tween(style.duration, easing = if (style == ThemeStyle.ACID) LinearEasing else LinearOutSlowInEasing))
    }
    return graphicsLayer {
        val remaining = 1f - progress.value
        alpha = progress.value
        translationY = remaining * (if (sheet) 32.dp else 9.dp).toPx()
        when (style) {
            ThemeStyle.GLASS -> { scaleX = 1f - .045f * remaining; scaleY = scaleX }
            ThemeStyle.ACID -> { translationY = 0f; translationX = if (remaining > .45f) 5.dp.toPx() else 0f }
            ThemeStyle.VAPOR -> translationX = when { remaining > .85f -> -2.dp.toPx(); remaining > .7f -> 2.dp.toPx(); else -> 0f }
            else -> Unit
        }
    }
}

// Record the background only. The controls sample concentric bands at slightly different
// magnifications, so the edge refracts real artwork without copying the screen to a bitmap.
private val LocalLens = staticCompositionLocalOf<GraphicsLayer?> { null }

@Composable
internal fun PlayerLens(modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    val refracting = if (Ios) !LowMotion && !LocalSimpleGlass.current else Style == ThemeStyle.GLASS
    val layer = if (refracting) rememberGraphicsLayer() else null
    CompositionLocalProvider(LocalLens provides layer) { Box(modifier, content = content) }
}

@Composable
internal fun Modifier.lensSource(): Modifier {
    val layer = LocalLens.current ?: return this
    return drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        drawLayer(layer)
    }
}

@Composable
private fun Modifier.lens(): Modifier {
    val layer = LocalLens.current ?: return this
    var origin by remember { mutableStateOf(Offset.Zero) }
    return onGloballyPositioned { origin = it.positionInRoot() }.drawWithCache {
        val radius = size.minDimension / 2f
        val rings = List(6) { i ->
            val r = radius * (1f - i * .045f)
            Path().apply {
                fillType = PathFillType.EvenOdd
                addOval(Rect(size.center, r))
                if (i < 5) addOval(Rect(size.center, r - radius * .045f))
            }
        }
        onDrawBehind {
            if (layer.size.width > 0) rings.forEachIndexed { i, path ->
                clipPath(path) {
                    scale(1.05f + .33f * (1f - i / 5f) * (1f - i / 5f)) {
                        translate(-origin.x, -origin.y) { drawLayer(layer) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Modifier.panel(radius: Dp = 24.dp, depth: Dp = 5.dp, inset: Boolean = false,
                            control: Boolean = false, main: Boolean = false, opaque: Boolean = false): Modifier {
    val style = Style
    if (Ios) return iosGlass(radius, inset, opaque, main, if (control) LocalLens.current else null)
    if (!style.illustrated) return softSurface(radius, depth, inset)
    val palette = LocalThemeColors.current
    val r = if (control && style != ThemeStyle.ACID) radius else minOf(style.panelRadius.dp, radius)
    val shape = RoundedCornerShape(r)
    val accent = LocalThemeAccent.current
    val surface = if (inset) palette.surfaceVariant else palette.surface
    val depthAlpha = if (opaque) .99f else .89f
    return when (style) {
        ThemeStyle.GLASS -> {
            val edge = Brush.linearGradient(listOf(Color.White.copy(.94f), Color.White.copy(.12f),
                Color(0xFFB9F9FF).copy(.28f), Color.White.copy(.75f)))
            val base = if (control) lens().background(Brush.verticalGradient(
                if(main) listOf(Color(0xFFE9FFDC),Color(0xFF79DD30),Color(0xFF39AB19),Color(0xFF97F459))
                else listOf(Color.White.copy(.88f),Color(0xCBA0EEFF),Color(0xCA45C9E4),Color(0xE0C7FFFF))),shape)
                else background(Brush.verticalGradient(listOf(Color.White.copy(depthAlpha),surface.copy(depthAlpha),
                    Color(0xFFCBF6FC).copy(depthAlpha))),shape)
            base.border(1.dp, edge, shape).clip(shape).drawWithCache {
                val glint = Brush.radialGradient(listOf(Color.White.copy(.62f), Color.Transparent),
                    Offset(size.width * .27f, size.height * .12f), size.minDimension.coerceAtLeast(1f) * .19f)
                onDrawBehind { if (control) drawRect(glint) }
            }
        }
        ThemeStyle.FRESH -> background(surface.copy(depthAlpha), shape)
            .border(if (control) 1.dp else Dp.Hairline, if (control) Color(0xFF64B5F6) else Color(0xFFD4D4CF).copy(.7f), shape)
            .clip(shape)
        ThemeStyle.ACID -> drawBehind {
            if (!inset) drawRect(Color(0xFFA020F0), topLeft = Offset(3.dp.toPx(), 3.dp.toPx()))
        }.background(if (main) accent else surface).border(1.dp, accent.copy(if (control) 1f else .64f)).clip(shape)
        ThemeStyle.VAPOR -> drawBehind {
            val corner = CornerRadius(r.toPx().coerceAtMost(size.minDimension / 2))
            for (i in 3 downTo 1) {
                val px = i.dp.toPx()
                val opacity = if (i == 1) .94f else .16f
                drawRoundRect(style.secondary().copy(opacity), Offset(-px, -px / 2), size, corner, Stroke(px))
                drawRoundRect(accent.copy(opacity), Offset(px, px / 2), size, corner, Stroke(px))
            }
        }.background(surface.copy(depthAlpha), shape).clip(shape)
        else -> this
    }
}

@Composable
internal fun Modifier.themeAction(radius: Dp, enabled: Boolean, selected: Boolean, control: Boolean = false,
                                  main: Boolean = false, onClick: () -> Unit): Modifier {
    val style = Style
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val quiet = LowMotion
    val ios = Ios
    val amount by animateFloatAsState(if (pressed) 1f else 0f,
        if (quiet) snap() else if ((ios || style == ThemeStyle.GLASS) && !pressed) spring(.52f, 360f)
        else if (ios) tween(85) else tween(when (style) { ThemeStyle.ACID -> 65; ThemeStyle.FRESH -> 230; else -> 110 }), label = "themePress")
    return graphicsLayer {
        scaleX = 1f - amount * (if (ios || style == ThemeStyle.GLASS) .08f else .03f)
        scaleY = 1f - amount * .05f
        alpha = if (!enabled) .55f else 1f - amount * .13f
        if (!ios && (style == ThemeStyle.VAPOR || style == ThemeStyle.ACID)) translationX = 2.dp.toPx() * amount
    }.panel(radius, inset = selected, control = control, main = main)
        .clickable(source, null, enabled, role = Role.Button, onClick = onClick)
}

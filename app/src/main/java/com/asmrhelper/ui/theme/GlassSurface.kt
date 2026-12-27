package com.asmrhelper.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private class ModalDepth { var count by mutableIntStateOf(0) }
internal val LocalSimpleGlass = staticCompositionLocalOf { false }
private val LocalDepth = staticCompositionLocalOf<ModalDepth?> { null }
internal val modalVisible: Boolean @Composable get() = (LocalDepth.current?.count ?: 0)>0

@Composable
internal fun GlassHost(content: @Composable () -> Unit) {
    val depth = remember { ModalDepth() }
    val pref = glassPrefs
    val enabled = Ios
    val context = LocalContext.current
    val limited = remember(context) {
        context.getSystemService(android.app.ActivityManager::class.java)?.isLowRamDevice == true
    }
    val blur = enabled && !limited && pref.blurBehind && Build.VERSION.SDK_INT >= 31 && depth.count > 0
    val radius = if (blur) (pref.material.blur * .095f).coerceAtMost(14f) else 0f
    val amount by animateFloatAsState(radius, if (LowMotion) snap() else tween(160), label="modal depth")
    CompositionLocalProvider(LocalDepth provides depth, LocalSimpleGlass provides limited) {
        Box(Modifier.fillMaxSize().iosTaps().then(if (enabled && Build.VERSION.SDK_INT >= 31)
            Modifier.graphicsLayer {
                val px = amount.dp.toPx()
                renderEffect = if (px > .5f) BlurEffect(px,px,TileMode.Clamp) else null
            } else Modifier)) { content() }
    }
}

@Composable
internal fun Modifier.iosTaps(): Modifier {
    if (!Ios || !glassPrefs.feedback) return this
    val view = LocalView.current
    return pointerInput(view) {
        awaitEachGesture {
            val down = awaitFirstDown(false, PointerEventPass.Initial)
            val origin = down.position
            var tap = true
            do {
                val event = awaitPointerEvent(PointerEventPass.Final)
                val c = event.changes.firstOrNull { it.id == down.id } ?: break
                if ((c.position - origin).getDistance() > viewConfiguration.touchSlop || event.changes.size > 1) tap=false
                if (!c.pressed && tap && c.isConsumed && c.uptimeMillis-down.uptimeMillis < 400)
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            } while (event.changes.any { it.pressed })
        }
    }
}

@Composable
internal fun PlayerBars(visible:Boolean,ink:Color) {
    if (!Ios || !visible) return
    val appearance=LocalAppearance.current
    val dark=ink.luminance()>.46f
    DisposableEffect(appearance,dark) {
        appearance.playerDark=dark
        onDispose { appearance.playerDark=null }
    }
}

@Composable
internal fun TrackModal() {
    val depth = LocalDepth.current
    if (Ios && depth != null) DisposableEffect(depth) {
        depth.count++
        onDispose { depth.count-- }
    }
}

// Retain the platform dialog's secure flags, insets, accessibility focus, back handling
// and the existing keep-screen-on owner. No screenshot of account or playback data.
@Composable
internal fun AppWindow(onDismissRequest: () -> Unit, properties: DialogProperties = DialogProperties(),
                       content: @Composable () -> Unit) {
    TrackModal()
    Dialog(onDismissRequest, properties) {
        if (Ios) Box(Modifier.iosTaps()) { content() } else content()
    }
}

@Composable
internal fun Modifier.iosEntrance(sheet: Boolean = false, corner: Boolean = false): Modifier {
    if (!Ios || LowMotion) return this
    val value = remember { Animatable(0f) }
    LaunchedEffect(Unit) { value.animateTo(1f, spring(.76f, if (sheet) 330f else 440f)) }
    return graphicsLayer {
        val p = value.value
        alpha = (p * 1.45f).coerceIn(0f,1f)
        transformOrigin = when { corner -> TransformOrigin(.93f,.03f)
            sheet -> TransformOrigin(.5f,1f); else -> TransformOrigin.Center }
        scaleX = 1f - (1f-p) * (if (corner) .23f else .045f)
        scaleY = if (corner) 1f - (1f-p)*.32f else scaleX
        translationY = (1f-p) * (if (sheet) size.height * .7f else if (corner) 0f else 12.dp.toPx())
    }
}

@Composable
internal fun Modifier.iosGlass(
    radius: Dp, inset: Boolean = false, opaque: Boolean = false, main: Boolean = false,
    source: GraphicsLayer? = null, localSample:Boolean = false
): Modifier {
    if (!Ios) return this
    val options = glassPrefs.material
    val shape = RoundedCornerShape(radius)
    val dark = TextPrimary.luminance() > .46f
    val base = if (dark) Color(0xFF202023) else Color(0xFFFBFBFD)
    val clear = !LocalSimpleGlass.current && Build.VERSION.SDK_INT>=31 && glassPrefs.blurBehind && options.blur>0
    val opacity = when {
        opaque && !clear -> .86f + options.tint*.00065f
        opaque -> .49f + options.tint*.0021f
        main -> .06f + options.tint*.0011f
        inset -> .08f + options.tint*.00145f
        else -> .14f + options.tint*.00155f
    }
    val light = options.light*.005f
    val rim = remember(light,dark,inset) {
        val specular = Color.White.copy(light*if (inset) .48f else .94f)
        val edge = (if (dark) Color.White else Color.Black).copy(.09f*light)
        Brush.linearGradient(0f to specular,.29f to edge,.58f to Color.White.copy(.18f*light),
            .77f to edge,1f to specular)
    }
    val fill = remember(base,opacity,light) {
        Brush.verticalGradient(0f to lerp(base,Color.White,.19f*light).copy((opacity+.15f*light).coerceAtMost(1f)),
            .24f to base.copy(opacity),.8f to base.copy(opacity),
            1f to lerp(base,Color.White,.18f*light).copy((opacity+.08f*light).coerceAtMost(1f)))
    }
    val lens = if (source != null && (options.bend>0 || options.blur>0))
        Modifier.refract(source,radius,options,localSample) else Modifier
    val lifted = if (!inset && (opaque || main || source!=null))
        shadow(if (opaque) 13.dp else 5.dp,shape,clip=false,
            ambientColor=Color.Black.copy(.28f),spotColor=Color.Black.copy(.24f)) else this
    return lifted.clip(shape).then(lens).background(fill)
        .border(if (inset) .4.dp else .65.dp,rim,shape)
}

// The recorded backdrop stays on the GPU. Filter one small crop per lens,
// without recording the controls themselves or copying the whole window.
@Composable
private fun Modifier.refract(source:GraphicsLayer,radius:Dp,options:GlassSettings,localSample:Boolean):Modifier {
    var origin by remember { mutableStateOf(Offset.Zero) }
    val optics = if (Build.VERSION.SDK_INT >= 33 && options.bend > 0)
        remember { runCatching { LensOptics() }.getOrNull() } else null
    val crop = if (Build.VERSION.SDK_INT >= 31 && (options.blur>0 || optics!=null))
        rememberGraphicsLayer() else null
    return onGloballyPositioned {
        origin = if (localSample) it.positionInParent() else it.positionInRoot()
    }.drawWithCache {
        val blur = (options.blur*.035f).dp.toPx()
        if (crop!=null && size.minDimension>0f) {
            val effect = if (Build.VERSION.SDK_INT >= 33 && optics!=null)
                runCatching { optics.filter(size,radius.toPx(),options,blur,8.dp.toPx()) }.getOrNull()
                else null
            crop.renderEffect = effect ?: if (blur>.5f) BlurEffect(blur,blur,TileMode.Clamp) else null
        }
        onDrawBehind {
            if (source.size.width<=0 || size.minDimension<=0f) return@onDrawBehind
            val offset = origin
            if (crop==null) translate(-offset.x,-offset.y) { drawLayer(source) }
            else {
                crop.record { translate(-offset.x,-offset.y) { drawLayer(source) } }
                drawLayer(crop)
            }
        }
    }
}

@androidx.annotation.RequiresApi(33)
private class LensOptics {
    private val shader = android.graphics.RuntimeShader("""
        uniform shader content;
        uniform float2 extent;
        uniform float radius;
        uniform float widthPx;
        uniform float bend;
        uniform float light;
        half4 main(float2 p) {
            float2 v = p - extent * 0.5;
            float2 q = abs(v) - (extent * 0.5 - radius);
            float2 corner = max(q, float2(0.0));
            float dist = radius - length(corner) - min(max(q.x,q.y),0.0);
            float2 n = sign(v) * (length(corner) > 0.001 ? corner/max(0.001,length(corner))
                : (q.x > q.y ? float2(1.0,0.0) : float2(0.0,1.0)));
            float edge = 1.0 - smoothstep(0.0,widthPx,dist);
            float2 uv = clamp(p - n * bend * edge * widthPx, float2(0.5),extent-0.5);
            half4 src = content.eval(uv);
            float spec = pow(abs(dot(n,float2(0.54,0.84))),6.0);
            float gain = light * edge * edge * (0.07 + 0.43 * spec);
            return half4(mix(src.rgb,half3(src.a),half(gain)),src.a);
        }
    """.trimIndent())

    fun filter(size:Size,corner:Float,options:GlassSettings,blur:Float,width:Float):RenderEffect {
        val radius = minOf(corner,size.minDimension*.5f)
        shader.setFloatUniform("extent",size.width,size.height)
        shader.setFloatUniform("radius",radius)
        shader.setFloatUniform("widthPx",minOf(width,radius*.48f).coerceAtLeast(1f))
        shader.setFloatUniform("bend",options.bend*.005f)
        shader.setFloatUniform("light",options.light*.005f)
        val lens = android.graphics.RenderEffect.createRuntimeShaderEffect(shader,"content")
        return (if (blur<=.5f) lens else android.graphics.RenderEffect.createChainEffect(lens,
            android.graphics.RenderEffect.createBlurEffect(blur,blur,android.graphics.Shader.TileMode.CLAMP)))
            .asComposeRenderEffect()
    }
}

@Composable
internal fun Modifier.iosPage():Modifier {
    val base = DarkBackground
    val accent = LocalAccentColor.current
    val dark = TextPrimary.luminance()>.46f
    val top = lerp(base,accent,if (dark) .36f else .22f)
    val bottom = lerp(base,Color(0xFF9476DA),if (dark) .26f else .16f)
    return this.background(base).then(if (Illustrated) Modifier.sceneBackdrop(subdued=true)
        .background(base.copy(.38f)) else Modifier.background(Brush.linearGradient(listOf(top,base,bottom))))
}

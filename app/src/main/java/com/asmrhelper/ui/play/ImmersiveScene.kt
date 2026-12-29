package com.asmrhelper.ui.play

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.asmrhelper.ui.theme.LowMotion
import com.asmrhelper.util.WordLyricLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*

@Composable
internal fun MonetBackdrop(art:Any?, tint:Color, modifier:Modifier) {
    val context=LocalContext.current
    val base=lerp(Color(0xff101421),tint.copy(alpha=1f),.32f)
    BoxWithConstraints(modifier.background(base)) {
        val wide=maxWidth>maxHeight
        val request=remember(art,context) { ImageRequest.Builder(context).data(art).size(1080,1080).build() }
        if (art!=null) AsyncImage(request,null,Modifier.fillMaxWidth(if(wide) .63f else 1f)
            .fillMaxHeight(if (wide) 1f else .76f).drawWithCache {
                val fade=if(wide) Brush.horizontalGradient(.48f to Color.Transparent,1f to base)
                    else Brush.verticalGradient(.42f to Color.Transparent,.83f to base.copy(alpha=.82f),1f to base)
                onDrawWithContent { drawContent();drawRect(fade) }
            },contentScale=ContentScale.Crop,alignment=Alignment.TopCenter)
    }
}

internal fun AssetManager.sceneImage(key:String):Bitmap =
    open("lyricstage/$key.webp").use { checkNotNull(BitmapFactory.decodeStream(it)) }

internal interface StageScene {
    fun line(line:WordLyricLine, next:String, until:Long, width:Float, height:Float, font:Float, lyricFace:Typeface):SceneLine
}

internal fun interface SceneLine {
    fun render(c:android.graphics.Canvas, now:Long, resting:Boolean, reduced:Boolean)
}

internal fun smooth(value:Float):Float {
    val v=value.coerceIn(0f,1f)
    return v*v*(3-2*v)
}

// One scene, one active line and one playback clock. Stage assets survive track and
// line changes. Leaving a scene releases the asset set without a process-wide cache.
@Composable
internal fun ImmersiveScene(settings:StageSettings, lines:List<WordLyricLine>,
    position:Long,offset:Long,visible:Boolean,playing:Boolean,speed:Float,fontSize:Int,
    captions:List<WordLyricLine>,modifier:Modifier) {
    if (lines.isEmpty()) return
    val style=settings.style
    val quiet=LowMotion
    val timer=playbackClock(position,offset,playing && !quiet,speed,visible,
        if (style==Performance.PRISM && !settings.open) 60 else 30)
    val assets=LocalContext.current.assets
    var renderer by remember(style,assets) { mutableStateOf<StageScene?>(null) }
    LaunchedEffect(style,assets,visible) {
        if(!visible) {
            kotlinx.coroutines.delay(600)
            renderer=null
            return@LaunchedEffect
        }
        if (renderer!=null) return@LaunchedEffect
        renderer=withContext(Dispatchers.Default) {
            when(style) {
                Performance.PRISM -> PrismScene(assets)
                Performance.WINDOW -> WindowScene(assets)
                Performance.STREET -> StreetScene(assets)
                else -> null
            }
        }
    }
    val index by remember(lines,timer) { derivedStateOf { stageLine(lines,timer.longValue) } }
    val gap by remember(lines,timer) { derivedStateOf {
        val now=timer.longValue
        gapUntil(lines,stageLine(lines,now),now)
    } }
    val text=lines.getOrNull(index) ?: return
    val density=LocalDensity.current
    val caption=captions.getOrNull(index)?.text.orEmpty()
    val scene=renderer
    BoxWithConstraints(modifier.clipToBounds().background(Color(0xff0b1226))) {
        if (scene==null || constraints.maxWidth<2 || constraints.maxHeight<2) return@BoxWithConstraints
        val scale=min(constraints.maxWidth,constraints.maxHeight)/450f
        val w=constraints.maxWidth/scale
        val h=constraints.maxHeight/scale
        val font=with(density) {fontSize.sp.toPx()}/scale
        var input:Modifier=Modifier
        if (style==Performance.STREET && scene is StreetScene) {
            val forecast=rememberWeather(settings,visible && (playing || settings.open))
            var view by remember { mutableStateOf(StreetView()) }
            input=Modifier.pointerInput(scene,scale) {
                detectDragGestures(onDragEnd={view=view.copy(quick=false)},
                    onDragCancel={view=view.copy(quick=false)}) { change,delta ->
                    change.consume()
                    view=StreetView((view.yaw-delta.x*.28f/scale).coerceIn(-60f,60f),
                        (view.pitch+delta.y*.18f/scale).coerceIn(6f,33f),true)
                }
            }
            val forecastState=rememberUpdatedState(forecast)
            LaunchedEffect(scene) {
                snapshotFlow { view to forecastState.value }.collect { (angle,weather) ->
                    scene.rebuild(angle,weather)
                }
            }
        }

        val family = MaterialTheme.typography.bodyLarge.fontFamily
        val resolver = LocalFontFamilyResolver.current
        val lyricFace = resolver.resolve(family, FontWeight.Bold).value as Typeface
        val captionFace = resolver.resolve(family).value as Typeface
        val current=remember(scene,lines,index,w,h,font,lyricFace) {
            scene.line(text,lines.getOrNull(index+1)?.text.orEmpty(),lineEnd(lines,index),w,h,font,lyricFace)
        }
        val translation=remember(caption,w,h,font,captionFace) {
            caption.takeIf { it.isNotBlank() }?.let {
                Block(it,font.coerceIn(21f,33f)*.75f,w*.84f,h*.085f,Layout.Alignment.ALIGN_CENTER,
                    captionFace,1f,true)
            }
        }
        val rest=gap
        Canvas(Modifier.fillMaxSize().then(input).semantics {
            if(rest==null) contentDescription=text.text
        }) {
            val c=drawContext.canvas.nativeCanvas
            c.save()
            c.scale(scale,scale)
            if (scene is WindowScene) scene.snow=settings.snow
            current.render(c,timer.longValue,rest!=null,quiet)
            if(rest==null) translation?.paint(c,w*.5f,h*.798f,android.graphics.Color.WHITE,.95f)
            c.restore()
        }
        if (rest!=null && style!=Performance.STREET) Box(Modifier.align(Alignment.Center)) { Interlude(timer,rest,quiet) }
    }
}

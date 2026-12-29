package com.asmrhelper.ui.play

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import com.asmrhelper.ui.components.MotionIcon as Icon
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.asmrhelper.ui.theme.*
import kotlin.math.*

internal fun Modifier.revealCover(progress: Float, origin: Float) = drawWithContent {
    val radius = hypot(size.width*.5f, size.height*max(origin,1-origin))*progress
    if(progress >= 1f) drawContent() else if(progress > 0f) {
        val clip = Path().apply { addOval(Rect(Offset(size.width*.5f, size.height*origin), radius)) }
        clipPath(clip) { this@drawWithContent.drawContent() }
    }
}

@Composable
internal fun EdgeArtwork(model: Any, edition: CoverEdition?, lightActive: Boolean) {
    val base = DarkBackground
    val quiet = LowMotion
    Box(Modifier.fillMaxWidth().fillMaxHeight(.56f).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(Brush.verticalGradient(0f to Color.Black,.56f to Color.Black,1f to Color.Transparent),blendMode=BlendMode.DstIn)
        }) {
        if (Ios) {
            AsyncImage(model, null, Modifier.fillMaxSize().blur(20.dp),contentScale=ContentScale.Crop)
            EditionArtwork(model, null, edition, lightActive, edge = true)
        } else Crossfade(model, animationSpec=tween(if(quiet) 0 else 420),label="edgeCover") { art ->
            AsyncImage(art, null, Modifier.fillMaxSize().blur(20.dp),contentScale=ContentScale.Crop)
            EditionArtwork(art, null, edition.takeIf { art == model }, lightActive, edge = true)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to base.copy(.65f),.31f to Color.Transparent,1f to base.copy(.36f))))
    }
}

@Composable
internal fun CoverDisc(model:Any?, title:String?, playing:Boolean, meter:PlayViewModel?, progress:Float,
                       duration:Long, seek:(Long)->Unit, palette:Pair<Color,Color>,
                       edition: CoverEdition?, lightActive: Boolean) {
    val prefs = LocalAppearance.current.motion
    val jelly = Style == ThemeStyle.GLASS
    val quiet = LowMotion
    val accent = LocalAccentColor.current
    val turn = remember { mutableFloatStateOf(0f) }
    val speed by animateFloatAsState(if(playing && !quiet) 1f else 0f,tween(if(quiet)0 else 590),label="recordSpeed")
    LaunchedEffect(playing,quiet) {
        if (!quiet) {
            var prev=withFrameNanos { it }
            while (playing || speed>0f) {
                withFrameNanos { now ->
                    turn.floatValue = (turn.floatValue + speed * ((now-prev)/1e9f).coerceAtMost(.08f) * 13.5f) % 360
                    prev=now
                }
            }
        }
    }
    val latest by rememberUpdatedState(progress)
    val onSeek by rememberUpdatedState(seek)
    var drag by remember(model) { mutableFloatStateOf(0f) }
    val ring = meter!=null
    Box(Modifier.fillMaxHeight().aspectRatio(1f), contentAlignment=Alignment.Center) {
        val touch = if (prefs["disc_seek"]==0 || duration<=0) Modifier else Modifier.pointerInput(model,duration) {
            var start = 0f
            detectHorizontalDragGestures(onDragStart={start=latest;drag=0f},
                onDragEnd={ onSeek(((start+drag).coerceIn(0f,1f)*duration).toLong());drag=0f },
                onDragCancel={drag=0f}) { change,dx ->
                change.consume()
                drag=(drag+dx/size.width).coerceIn(-start,1f-start)
            }
        }
        Box(Modifier.fillMaxSize(if(ring) .68f else .9f).then(touch)
            .shadow(9.dp,CircleShape).clip(CircleShape)
            .background(if (jelly) Color(0xCC0DBDCE) else Color(0xFF090C12)),
            contentAlignment=Alignment.Center) {
            Canvas(Modifier.fillMaxSize()){
                val r=size.minDimension/2
                val clear=Color.Transparent
                drawCircle(Brush.sweepGradient(listOf(clear,Color.White.copy(.35f),clear,
                    if(jelly) Color(0x99FFE4A0) else Color.White.copy(.12f),clear,Color.White.copy(.29f),clear)))
                for(i in 39..98)drawCircle(Color.White.copy(if(i%8==0).26f else .10f),r*i/100,style=Stroke(.56.dp.toPx()))
                if(jelly)drawCircle(Color.White.copy(.73f),r*.98f,style=Stroke(1.6.dp.toPx()))
            }
            Box(Modifier.fillMaxSize(.39f).graphicsLayer { rotationZ=turn.floatValue+drag*360 }
                .clip(CircleShape).background(accent),contentAlignment=Alignment.Center) {
                if(model!=null) EditionArtwork(model, title, edition, lightActive)
                else Icon(Icons.Filled.MusicNote,title,tint=Color.White)
                Box(Modifier.fillMaxSize(.10f).background(Color(0xFF10111B),CircleShape).border(1.dp,Color.White,CircleShape))
            }
        }
        if(meter!=null) LiveSpectrum(meter,Modifier.fillMaxSize(),attached=true,artwork=palette)
    }
}

@Composable
internal fun SquareArt(model:Any?, title:String?, edition: CoverEdition? = null, lightActive: Boolean = false) {
    val quiet=LowMotion
    Box(Modifier.fillMaxHeight(.91f).aspectRatio(1f).panel(22.dp,7.dp)
        .clip(themeShape(20.dp)).background(DarkSurfaceVariant),contentAlignment=Alignment.Center) {
        if (Ios && model != null) {
            EditionArtwork(model, title, edition, lightActive)
        } else Crossfade(model,animationSpec=tween(if(quiet)0 else 285),label="art") { art ->
            Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                Icon(Icons.Filled.MusicNote,title,Modifier.size(58.dp),tint=LocalAccentColor.current.copy(.5f))
                if(art!=null) EditionArtwork(art, title, edition.takeIf { art == model }, lightActive)
            }
        }
    }
}

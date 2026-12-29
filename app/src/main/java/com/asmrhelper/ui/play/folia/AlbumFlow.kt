package com.asmrhelper.ui.play.folia

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import com.asmrhelper.ui.theme.*
import kotlin.math.*

// Reuse the same two cover colors as the lyrics engine. The clock invalidates only
// drawing, so the shaders are reused while playback advances.
@Composable
internal fun AlbumFlow(primary:Color,secondary:Color,clock:LongState) {
    val duration = if (LowMotion) 0 else 730
    val a by animateColorAsState(primary,tween(duration),label="cover wash")
    val b by animateColorAsState(secondary,tween(duration),label="cover shade")
    Box(Modifier.fillMaxSize().drawWithCache {
        val w=size.width
        val h=size.height
        val r=max(w,h).coerceAtLeast(1f)
        val dusk=lerp(lerp(a,b,.5f),Color.Black,.82f)
        val base=Brush.linearGradient(listOf(lerp(a,dusk,.42f),lerp(b,dusk,.57f),dusk))
        val center=Offset(w*.5f,h*.5f)
        fun haze(color:Color,reach:Float) = Brush.radialGradient(
            listOf(color,color.copy(.33f),color.copy(0f)), center, reach*r)
        val top=haze(a,.66f)
        val bottom=haze(b,.6f)
        val glow=haze(lerp(a,Color.White,.24f),.43f)
        val shade=Brush.verticalGradient(listOf(Color.Black.copy(.23f),Color.Transparent,
            Color.Black.copy(.39f),Color.Black.copy(.57f)))
        onDrawBehind {
            val t = (clock.longValue%48000L)/48000f*6.283185f
            drawRect(base)
            translate(.36f*w*cos(t*2f),h*(-.25f+.14f*sin(3*t))) { drawCircle(top,.66f*r,center,.87f) }
            translate(-.41f*w*cos(2*t),.31f*h*sin(2*t+.8f)) { drawCircle(bottom,.60f*r,center,.87f) }
            translate(.4f*w*sin(t*3f),.27f*h*cos(t*2f)) {
                scale(1.45f,.72f,center) { drawCircle(glow,.43f*r,center,.62f) }
            }
            drawRect(shade)
        }
    })
}

package com.asmrhelper.ui.play

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import com.asmrhelper.player.SpectrumHistory
import kotlin.math.*

internal class ReactiveInk {
    private val brushPath = Path()
    private val x = FloatArray(121)
    private val y = FloatArray(121)
    private val bend = FloatArray(121)
    private val trio = arrayOf(Color(0xFFFF945C),Color(0xFFC28AFF),Color(0xFF46E1FF))

    fun paint(d:DrawScope, mode:Int, history:SpectrumHistory?, variant:Int, amp:Float,
              primary:Color, secondary:Color, native:Boolean, quiet:Boolean) = with(d) {
        val w = size.width
        val h = size.height
        if (w < 1 || h < 1) return@with
        fun band(k:Int, delay:Float=0f) = history?.at(k,delay) ?: (.56f+.28f*sin(delay+k*2f))
        fun color(k:Int) = if (native) trio[k] else lerp(primary,secondary,k*.5f)
        val path = brushPath
        when (mode) {
            1 -> for (k in 0..2) {
                val ink = color(k)
                val energy = band(k)
                for (i in 0..120) {
                    val u = i/120f
                    val v = 2*u-1
                    val delay = abs(v)*(8.7f+k*.93f)
                    val e = .68f*band(k,delay)+.32f*band(k,delay+1)
                    val echo = band(k,delay+2.5f)
                    val a = (if (variant==2) 7.43f else 3.47f)*v + 1.68f + 2.0944f*k +
                        .25f*sin(v*3.32f+k)+.5f*echo+.27f*(e-echo)
                    val edge = sin(PI.toFloat()*u).coerceAtLeast(0f).pow(.68f)
                    x[i] = w*u
                    y[i] = if (variant==0) h*(.805f-.237f*k-.178f*amp*e*edge+.014f*sin(4*v+k))
                    else h*(.5f+.052f*(1-k)*(1-edge)+sin(a)*(.126f+.20f*amp*e+.04f*echo)*(.48f+.52f*edge)+.017f*sin(2*a))
                    bend[i] = h*(.033f+.063f*e+.039f*echo)*(.22f+.78f*edge)*cos(a+.54f)
                }
                for (j in 0..12) {
                    path.reset()
                    for (i in 0..120) {
                        val v = y[i]+bend[i]*j/12f
                        if (i==0) path.moveTo(x[i],v) else path.lineTo(x[i],v)
                    }
                    if (j==0) {
                        drawPath(path,ink,.09f+.12f*energy,style=Stroke(7.dp.toPx()))
                        drawPath(path,ink,.82f,style=Stroke((1.25f+energy).dp.toPx()))
                    } else drawPath(path,ink,if(j==12) .43f else .08f+.04f*energy,style=Stroke(.86.dp.toPx()))
                }
            }
            4 -> {
                val base = h*when(variant){0->.79f; 2->.61f;else->.5f}
                val gain = h*amp*when(variant){0->.65f; 2->.49f;else->.395f}
                val paint = if(native) Brush.horizontalGradient(listOf(Color(0xFF6145EE), Color(0xFF90FFFF),Color(0xFF8563FF)))
                    else Brush.horizontalGradient(listOf(primary,secondary,primary))
                for (i in 0..120) {
                    val v = abs(i/60f-1f)
                    x[i] = w*i/120
                    y[i] = gain*(1-v).pow(1.65f)*(history?.envelope(v*38) ?: (.74f+.18f*cos(v*19)))
                }
                for (side in 0..(if(variant==0) 0 else 1)) {
                    val scale = if (side==0) 1f else if(variant==2) -.46f else -1f
                    val alpha = if (side==1 && variant==2) .45f else 1f
                    for (layer in 0..5) {
                        path.reset()
                        path.moveTo(0f,base)
                        for (i in 1..120) path.lineTo(x[i],base-y[i]*scale*(1-.15f*layer))
                        if(layer==0) {
                            drawPath(path,paint,.094f*alpha,style=Stroke(9.dp.toPx()))
                            drawPath(path,paint,alpha,style=Stroke(1.9.dp.toPx()))
                            path.close()
                            drawPath(path,paint,.13f*alpha)
                        } else drawPath(path,paint,.17f*alpha,style=Stroke(.8.dp.toPx()))
                    }
                }
            }
            3 -> {
                val r = size.minDimension*.45f
                val c = center
                val power = maxOf(band(0),band(1),band(2))
                val core = r*(.09f+.14f*power*amp)
                drawCircle(Brush.radialGradient(listOf(Color.White, color(0), Color.Transparent),c,core), core,c)
                for(k in 0..2) {
                    val duration = when(k){0->.88f;1->.71f;else->.41f}
                    val age = (history?.age(k) ?: (.36f+.03f*k))/duration
                    val strength = history?.impulse?.get(k) ?: 1f
                    val ink = color(k)
                    val level = band(k)
                    val fade = (1-age).coerceIn(0f,1f).pow(1.5f)*strength
                    val radius = r*(.13f+(1-(1-age).coerceIn(0f,1f).pow(2.2f))*(.52f+.4f*strength)*amp)
                    if(k==0 && fade>0 && !quiet)drawCircle(ink,radius,c,fade,Stroke(1.4.dp.toPx()))
                    for(i in 0..71){
                        val a = 2.39996f*i + 2.09f*k
                        val dir = Offset(cos(a),sin(a))
                        val seed = i*37%71/71f
                        val pos = c+dir*(r*(.19f+.13f*seed+.35f*level))
                        drawCircle(ink, (.55f+.95f*seed).dp.toPx(),pos,.24f+.62f*level)
                        if(fade<=0 || quiet) continue
                        val angle = a + if(k==1) .86f*age+.31f*sin(a*3) else 0f
                        val ray = Offset(cos(angle),sin(angle))
                        val pt = c+ray*(radius*when(k){0->.93f+.14f*seed;1->.78f+.19f*sin(angle*5)+.24f*seed;else->.53f+.63f*seed})
                        drawLine(ink,pt,pt-ray*(r*(if(k==2) .17f else .05f)*seed), (1+seed).dp.toPx(), StrokeCap.Round,alpha=fade)
                        if(i%4==0)drawCircle(ink,4.dp.toPx(),pt,fade*.16f)
                    }
                }
            }
        }
    }
}

package com.asmrhelper.ui.play

import android.content.res.AssetManager
import android.graphics.*
import android.text.Layout
import com.asmrhelper.util.WordLyricLine
import kotlin.math.*
import kotlin.random.Random

internal class PrismScene(assets:AssetManager):StageScene {
    private val sky=assets.sceneImage("prism")
    private val ribbon=assets.sceneImage("ribbon")
    private val arc=assets.sceneImage("arc")
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val random=Random(184)
    private val particles=FloatArray(4*90){random.nextFloat()}
    private val colors=intArrayOf(0xffb9faff.toInt(),0xff9eafff.toInt(),0xffffc6f9.toInt(),
        0xffffd79c.toInt(),0xffa5fddd.toInt())
    private val halo=RadialGradient(0f,0f,1f,0x727fabff,0x007fabff,Shader.TileMode.CLAMP)
    private val trails=FloatArray(4*108)

    override fun line(line:WordLyricLine,next:String,until:Long,width:Float,height:Float,font:Float,lyricFace:Typeface):SceneLine {
        val center=Layout.Alignment.ALIGN_CENTER
        val w=width*.89f
        val y=height*.46f
        val x=width*.5f
        val fontSize=(font*2.18f).coerceIn(22f,96f)
        val main=Block(line.text,fontSize,w,height*.39f,center,lyricFace,1.03f,false)
        val units=sungUnits(line,until)
        val split=if(next.length>1) next.offsetByCodePoints(0,(next.codePointCount(0,next.length)+1)/2) else next.length
        val upper=Block(next.take(split),min(width*.321f,fontSize*2.4f),width,height*.225f,center,lyricFace,1f,false)
        val lower=Block(next.drop(split),min(width*.321f,fontSize*2.4f),width,height*.21f,center,lyricFace,1f,false)
        val outline=LinearGradient(0f,0f,width,0f,colors,null,Shader.TileMode.CLAMP)
        upper.ink.shader=outline;upper.ink.style=Paint.Style.STROKE
        lower.ink.shader=outline;lower.ink.style=Paint.Style.STROKE
        val whole=RectF(0f,0f,width,height)
        val rainbow=RectF(-width*.67f,-height*.31f,width*.67f,height*.31f)
        val refraction=RectF(0f,-width*1.17f,width*1.17f,0f)
        val h=main.h.coerceAtLeast(1f)
        // Only the active line has a mask. Scan the same ink into filaments on entry and exit.
        val rasterScale=min(1.6f,850f/w)
        val bitmap=Bitmap.createBitmap(ceil(w*rasterScale).toInt().coerceAtLeast(1),
            ceil(h*rasterScale).toInt().coerceAtLeast(1),Bitmap.Config.ALPHA_8)
        val raster=Canvas(bitmap)
        raster.scale(rasterScale,rasterScale)
        main.paint(raster,w/2,h/2,Color.WHITE)
        val src=Rect()
        val dest=RectF()
        val ink=main.ink
        val length=(until-line.startMs).coerceAtLeast(1L)
        val transition=min(895f,length*.162f).coerceAtLeast(1f)
        val cx=FloatArray(units.size)
        val cy=FloatArray(units.size)
        units.forEachIndexed { i,u ->
            val l=main.layout
            val row=l.getLineForOffset(u.from)
            cx[i]=x+(l.getPrimaryHorizontal(u.from)+ink.measureText(line.text,u.from,u.to)*.5f-l.width/2)*main.fit
            cy[i]=y+(l.getLineBaseline(row)-l.height/2-ink.textSize*.4f)*main.fit
        }
        return SceneLine { c,now,resting,reduced ->
            val t=if(reduced)0f else now/1000f
            paint.shader=null;paint.style=Paint.Style.FILL;paint.color=Color.WHITE
            c.drawBitmap(sky,null,whole,paint)
            c.save()
            c.translate(x,y);c.rotate(7*sin(t*.52f))
            c.drawBitmap(ribbon,null,rainbow,paint);c.restore()
            c.save()
            c.translate(-.16f*width,.9f*height)
            c.rotate(10f+2.6f*sin(t))
            paint.alpha=(189+41*cos(t*1.2f)).toInt()
            c.drawBitmap(arc,null,refraction,paint);c.restore()
            for (k in 0..1) {
                c.save()
                c.translate(width*(if(k==0).17f else .83f),height*(if(k==0).15f else .74f))
                c.rotate(t*6+53*k)
                paint.color=colors[k]
                paint.alpha=(90*(.5f+.5f*cos(t*1.6f+3*k)).pow(2)).toInt()
                paint.style=Paint.Style.STROKE;paint.strokeWidth=.85f
                c.drawOval(-44f,-25f,44f,25f,paint)
                c.rotate(67f)
                c.drawOval(-41f,-29f,41f,29f,paint)
                c.drawRect(-21f,-21f,21f,21f,paint)
                c.restore()
            }
            paint.style=Paint.Style.FILL
            for(i in 0 until 90){
                val k=i*4
                val px=particles[k]*width+sin(t*.67f+i)*12
                val py=(particles[k+1]*height-t*(1+particles[k+2]*6))%height
                val yy=if(py<0) py+height else py
                val spec=abs(sin(particles[k]*15+t*(.61f+particles[k+2]))).pow(12)
                val r=.47f+particles[k+3]*3.5f
                paint.color=colors[i%colors.size];paint.alpha=(29+179*spec).toInt()
                c.save();c.translate(px,yy);c.rotate(26*t+i*31f)
                c.drawRect(-r*.6f,-r,r*.6f,r,paint)
                if(i%5==0 && spec>.28f) {
                    c.drawLine(-6f,0f,6f,0f,paint);c.drawLine(0f,-7f,0f,7f,paint)
                }
                c.restore()
            }
            if(resting)return@SceneLine
            val phase=linePhase(now,line.startMs,until)
            val opacity=if(reduced).2f else (.17f+.055f*sin(t*3.9f))*smooth(phase*6)*smooth((1-phase)*7)
            upper.paint(c,x+sin(t*.49f)*9,y-height*.195f,Color.WHITE,opacity)
            lower.paint(c,x-cos(t*.51f)*11,y+height*.19f,Color.WHITE,opacity)
            val enter=1-smooth((now-line.startMs)/transition)
            val exit=smooth(1-(until-now)/transition)
            val shift=if(reduced)0f else enter+exit
            val direction=if(enter>0)-1 else 1
            val blend=smooth(shift*8)
            if (blend>0 && shift<.995f) {
                val move=direction*shift.pow(1.43f)
                paint.color=Color.WHITE;paint.alpha=(blend*190).toInt()
                val step=max(2,bitmap.height/83)
                var count=0
                for(i in 0 until bitmap.height step step) {
                    val edge=min(bitmap.height,i+step)
                    val dx=move*(width*(.87f+.18f*sin(i*2.55f)+.07f*cos(i*.2f)))
                    val dy=move*20*sin(i*.31f)
                    src.set(0,i,bitmap.width,edge)
                    val left=x-w/2+dx
                    val top=y-h/2+i/rasterScale+dy
                    dest.set(left,top,left+w,top+(edge-i)/rasterScale)
                    c.drawBitmap(bitmap,src,dest,paint)
                    if(i%3==0 && count<trails.size) {
                        val px=left+w*(.5f+.37f*sin(i*7.7f))
                        trails[count++]=px;trails[count++]=top
                        trails[count++]=px+direction*width*.6f*shift*(1-shift)*4;trails[count++]=top
                    }
                }
                paint.color=0xffb7eaff.toInt();paint.alpha=(blend*84).toInt()
                c.drawLines(trails,0,count,paint)
            }
            if (blend<1f) {
                val lift=if(reduced)0f else 3.5f*sin(t*1.15f)
                val alpha=1f-blend
                val index=units.indexOfLast { it.start<=now }
                val sung=if(index<0) 0f else units[index].phase(now)
                val edge=if(index<0) 0f else units[index].from+(units[index].to-units[index].from)*sung
                main.paint(c,x,y+lift,0xffe5e5ff.toInt(),.48f*alpha)
                if(index>=0){
                    ink.setShadowLayer(13f,0f,0f,colors[index%colors.size])
                    main.paint(c,x,y+lift,0xfffff5e4.toInt(),alpha,edge)
                    ink.clearShadowLayer()
                    val flash=sin(PI.toFloat()*sung).coerceAtLeast(0f)*alpha
                    if(flash>.015f && !reduced){
                        c.save()
                        c.translate(cx[index],cy[index]+lift)
                        paint.shader=halo;paint.alpha=(flash*255).toInt()
                        c.save();c.scale(96f,96f);c.drawCircle(0f,0f,1f,paint);c.restore()
                        paint.shader=null;paint.color=Color.WHITE;paint.alpha=(flash*206).toInt()
                        c.translate(17f,-21f)
                        c.drawLine(-65*flash,0f,65*flash,0f,paint)
                        c.drawLine(0f,-14*flash,0f,14*flash,paint)
                        c.drawCircle(0f,0f,3f*flash,paint);c.restore()
                    }
                }
            }
        }
    }
}

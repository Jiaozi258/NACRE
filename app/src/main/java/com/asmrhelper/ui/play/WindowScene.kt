package com.asmrhelper.ui.play

import android.content.res.AssetManager
import android.graphics.*
import com.asmrhelper.util.WordLyricLine
import kotlin.math.*
import kotlin.random.Random

// Reuse the same moving city textures for the view behind the mist and the
// cleared finger trails. No full-screen saveLayer, readback or per-frame blur.
internal class WindowScene(assets:AssetManager):StageScene {
    private val face=Typeface.createFromAsset(assets,"lyricstage/LongCang-Regular.ttf")
    private val fog=assets.sceneImage("fog")
    private val layers=Array(3){ assets.sceneImage("night$it") }
    private val city=Array(3){ BitmapShader(layers[it],Shader.TileMode.REPEAT,Shader.TileMode.CLAMP) }
    private val speed=floatArrayOf(40f,120f,280f)
    private val matrix=Matrix()
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val water=Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap=Paint.Cap.ROUND }
    private val rng=Random(172)
    private val rain=FloatArray(300){rng.nextFloat()}
    var snow=false

    private fun bead(c:Canvas,x:Float,y:Float,r:Float) {
        water.color=0x70091629
        c.drawOval(x-r,y-r*1.45f,x+r,y+1.45f*r,water)
        water.color=0x86cdeeff.toInt()
        c.drawOval(x-r*.72f,y+.28f*r,x+r*.72f,y+1.21f*r,water)
        water.color=0xd8f4ffff.toInt()
        c.drawCircle(x-r*.32f,y-r*.63f,.3f*r,water)
    }

    private class Mark(val text:String,val size:Float,val x:Float,val y:Float,val angle:Float,
                       val start:Long,val duration:Long,val dripX:Float,val dripY:Float)

    override fun line(line:WordLyricLine,next:String,until:Long,width:Float,height:Float,font:Float,lyricFace:Typeface):SceneLine {
        val units=sungUnits(line,until)
        val random=Random(line.text.hashCode())
        val wide=width>height
        val n=units.size
        val columns=if(wide) ceil(n/3.0).toInt().coerceAtLeast(1) else ceil(n/7.0).toInt().coerceAtLeast(1)
        val rows=ceil(n.toFloat()/columns).toInt().coerceAtLeast(1)
        val cell=min(width*.84f/columns, height*.62f/rows)
        val size=min(cell*.92f,(font*3.25f).coerceIn(72f,116f))
        val ink=Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            typeface=face;textAlign=Paint.Align.CENTER;textSize=size
        }
        val marks=ArrayList<Mark>()
        val bounds=Rect()
        for((i,unit) in units.withIndex()){
            val str=line.text.substring(unit.from,unit.to)
            val col=if(wide) i%columns else i/rows
            val row=if(wide) i/columns else i%rows
            val slot=width*.84f/columns
            val x=width*.5f+slot*(col-(columns-1)*.5f)+
                (if(columns==1) (row-(rows-1)*.5f)*width*.054f else 0f)+
                (random.nextFloat()-.5f)*min(slot*.18f,cell*.48f)
            val y=height*.423f+(row-(rows-1)*.5f)*min(height*.62f/rows,size*1.32f)
            ink.textSize=size
            val maxWidth=if(columns==1)width*.58f else slot*.87f
            ink.textSize=size*min(1f,maxWidth/ink.measureText(str).coerceAtLeast(1f))
            ink.getTextBounds(str,0,str.length,bounds)
            val base=y-bounds.exactCenterY()
            val dur=((unit.end-unit.start)*.56f).toLong().coerceIn(70,540)
            // Place the drip on a low point of an actual glyph, including English descenders.
            val glyph=Path()
            ink.getTextPath(str,0,str.length,x,base,glyph)
            val rect=RectF()
            @Suppress("DEPRECATION")
            glyph.computeBounds(rect,true)
            val region=Region()
            region.setPath(glyph,Region(0,0,width.toInt(),height.toInt()))
            val edge=region.bounds
            var dx=x
            var dy=base+bounds.bottom
            if (!edge.isEmpty) {
                search@ for (py in edge.bottom-1 downTo max(edge.top,edge.bottom-8)) {
                    for (px in edge.left until edge.right) if(region.contains(px,py)){
                        dx=px.toFloat();dy=py.toFloat();break@search
                    }
                }
            }
            val angle=(random.nextFloat()-.5f)*17f
            val rad=angle*PI.toFloat()/180
            marks+=Mark(str,ink.textSize,x,base,angle,unit.start,dur,
                x+(dx-x)*cos(rad)-(dy-base)*sin(rad),base+(dy-base)*cos(rad)+(dx-x)*sin(rad))
        }
        val screen=RectF(0f,0f,width,height)
        val vignette=LinearGradient(0f,0f,0f,height,intArrayOf(0x65001024,0x00010512,0x00020b1c,0x9300091b.toInt()),null,Shader.TileMode.CLAMP)
        return SceneLine { c,now,resting,reduced ->
            val t=if (reduced) 0f else now*.001f
            val scale=height/790f
            for(i in 0..2) {
                matrix.setScale(1024f*scale/layers[i].width,height/layers[i].height)
                matrix.postTranslate(-((t*speed[i])%1024)*scale,0f)
                city[i].setLocalMatrix(matrix)
                paint.shader=city[i];paint.alpha=255
                c.drawRect(screen,paint)
            }
            paint.shader=null
            if(snow){
                water.color=0xbbe4edff.toInt()
                for(i in 0 until 91) {
                    val v=rain[i*3]
                    val x=(rain[i*3+1]*width-t*(110+v*104))%width
                    c.drawCircle(if(x<0)x+width else x,(rain[i*3+2]*height+t*(26+v*53))%height,1f+v*2.6f,water)
                }
            }
            c.drawBitmap(fog,null,screen,paint)
            for(i in 0 until 28) {
                val x=rain[i*3]*width
                val v=rain[i*3+1]
                val y=(rain[i*3+2]*height+t*(if(snow)4f else 19f)*v*v)%height
                bead(c,x,y,.8f+v*1.85f)
            }
            if (!resting) for (i in marks.indices) {
                val m=marks[i]
                if (now<m.start) continue
                val age=now-m.start
                val progress=if(reduced)1f else smooth(age.toFloat()/m.duration)
                val opacity=if(reduced)1f else smooth((until-now)/min(370f,(until-line.startMs)*.12f).coerceAtLeast(1f))
                ink.textSize=m.size
                ink.shader=null
                c.save()
                c.rotate(m.angle,m.x,m.y)
                val extent=ink.measureText(m.text)*.52f+3
                if(progress<1) c.clipRect(m.x-extent,m.y-m.size*1.4f,m.x-extent+2*extent*progress,m.y+m.size*.5f)
                ink.color=Color.rgb(182,214,225)
                ink.alpha=(opacity*96).toInt()
                ink.style=Paint.Style.FILL_AND_STROKE
                ink.strokeWidth=m.size*.035f
                c.drawText(m.text,m.x,m.y+1.1f,ink)
                ink.strokeWidth=m.size*.019f
                for(k in 0..2){
                    ink.shader=city[k];ink.alpha=(opacity*228).toInt()
                    c.drawText(m.text,m.x,m.y,ink)
                }
                ink.shader=null
                ink.color=Color.rgb(1,12,25);ink.alpha=(opacity*93).toInt()
                c.drawText(m.text,m.x,m.y,ink)
                c.restore()
                if(progress>=1f && opacity>.4f && !reduced){
                    val a=(age-m.duration)*.001f
                    val d=min(m.size*1.24f,a*a*(if(snow)5.6f else 9.4f))
                    val x=m.dripX+sin(d*.11f)*min(1.35f,d*.08f)
                    water.strokeWidth=2.3f;water.color=0x69001125
                    c.drawLine(m.dripX,m.dripY,x,m.dripY+d,water)
                    water.color=0x60ddfaff;water.strokeWidth=.7f
                    c.drawLine(m.dripX+.6f,m.dripY,x+.6f,m.dripY+d,water)
                    bead(c,x,m.dripY+d,min(3.4f,m.size*.061f)*smooth(.3f+a*3))
                }
            }
            paint.shader=vignette
            c.drawRect(screen,paint)
        }
    }
}

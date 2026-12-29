package com.asmrhelper.ui.play

import android.content.res.AssetManager
import android.graphics.*
import android.text.Layout
import androidx.compose.runtime.*
import com.asmrhelper.util.WordLyricLine
import kotlinx.coroutines.*
import org.json.JSONArray
import kotlin.math.*
import kotlin.random.Random

internal data class StreetView(val yaw:Float=21f,val pitch:Float=16f,val quick:Boolean=false)

private class Camera(view:StreetView) {
    private val a=view.yaw*PI.toFloat()/180
    private val b=view.pitch*PI.toFloat()/180
    private val ca=cos(a)
    private val sa=sin(a)
    private val cb=cos(b)
    private val sb=sin(b)
    private val s=min(31.4f,419/(13.6f*ca+8*abs(sa)))
    fun project(x:Float,y:Float,z:Float):FloatArray {
        val r=sa*x+ca*(z+1.66f)
        return floatArrayOf(225+s*(x*ca-(z+1.66f)*sa),514-s*(y*cb-r*sb),r*cb+y*sb)
    }
    fun sign(x:Float,y:Float,z:Float,width:Float,height:Float):Matrix {
        val p=project(x,y,z)
        val q=project(x+width,y,z)
        val r=project(x,y-height,z)
        return Matrix().apply { setPolyToPoly(floatArrayOf(0f,0f,1000f,0f,0f,300f),0,
            floatArrayOf(p[0],p[1],q[0],q[1],r[0],r[1]),0,3) }
    }
}

private class Material(assets:AssetManager,key:String) {
    val color=if(key.startsWith("#")) Color.parseColor(key) else 0
    private val map=if(color!=0) null else assets.sceneImage(key)
    val width=map?.width ?: 0
    val height=map?.height ?: 0
    val pixels=map?.let { bitmap ->
        IntArray(width*height).also { bitmap.getPixels(it,0,width,0,0,width,height);bitmap.recycle() }
    }
}
private class Solid(val x:Float,val y:Float,val z:Float,val w:Float,val h:Float,val d:Float,
                    val front:Material,val side:Material,val roof:Material)
private class StoreFrame(image:Bitmap,val top:Matrix,val door:Matrix,val weather:StreetWeather) {
    val shader = BitmapShader(image, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
        setLocalMatrix(Matrix().apply { setScale(450f/image.width,790f/image.height) })
    }
}

// Read original model coordinates in metres. The same projection drives geometry,
// depth tests and both live signs. Rebuild only for an actual camera or sky change.
internal class StreetScene(private val assets:AssetManager):StageScene {
    private val model=ArrayList<Solid>()
    private var frame by mutableStateOf<StoreFrame?>(null)
    // Only the worker coroutine touches scratch storage. Never mutate an image
    // already handed to the Android display list.
    private var dragPixels=IntArray(0)
    private var dragDepth=FloatArray(0)
    private var skyName=""
    private var sky:Bitmap?=null
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val rng=Random(19)
    private val particles=FloatArray(3*100){rng.nextFloat()}
    private val streaks=FloatArray(400)
    private val bounds=RectF(0f,0f,450f,790f)
    private val shade=LinearGradient(0f,585f,0f,790f,0x00091829,0xc0091323.toInt(),Shader.TileMode.CLAMP)
    init {
        val materials=mutableMapOf<String,Material>()
        val rows=JSONArray(assets.open("lyricstage/store.json").bufferedReader().use {it.readText()})
        repeat(rows.length()) { i ->
            val row=rows.getJSONArray(i)
            fun n(k:Int)=row.getDouble(k).toFloat()
            fun mat(k:Int)=materials.getOrPut(row.getString(k)){ Material(assets,row.getString(k)) }
            model+=Solid(n(0),n(1),n(2),n(3),n(4),n(5),mat(6),mat(7),mat(8))
        }
    }

    suspend fun rebuild(view:StreetView, weather:StreetWeather) {
        frame=withContext(Dispatchers.Default) { raster(view,weather) }
    }

    private suspend fun raster(view:StreetView,weather:StreetWeather):StoreFrame {
        val cam=Camera(view)
        val d=if(view.quick) .68f else 1.4f
        val w=(450*d).roundToInt()
        val h=(790*d).roundToInt()
        if (skyName!=weather.sky) {
            sky=assets.sceneImage(weather.sky)
            skyName=weather.sky
        }
        val image=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(image)
        canvas.scale(d,d)
        canvas.drawBitmap(sky!!,null,bounds,Paint(Paint.FILTER_BITMAP_FLAG))
        val pixels: IntArray
        val depth: FloatArray
        if(view.quick) {
            if (dragPixels.size != w*h) {
                dragPixels=IntArray(w*h)
                dragDepth=FloatArray(w*h)
            }
            pixels=dragPixels
            depth=dragDepth
        } else {
            dragPixels=IntArray(0)
            dragDepth=FloatArray(0)
            pixels=IntArray(w*h)
            depth=FloatArray(w*h)
        }
        depth.fill(-1000f)
        image.getPixels(pixels,0,w,0,0,w,h)
        fun face(a:FloatArray,b:FloatArray,c:FloatArray,mat:Material,snow:Boolean=false){
            val x=a[0]*d; val y=a[1]*d
            val ux=b[0]*d-x;val uy=b[1]*d-y;val vx=c[0]*d-x;val vy=c[1]*d-y
            val determinant=ux*vy-uy*vx
            if(determinant<=.0001f)return
            val inv=1f/determinant
            val x0=max(0,(x+min(0f,ux)+min(0f,vx)).toInt())
            val x1=min(w,1+(x+max(0f,ux)+max(0f,vx)).toInt())
            val y0=max(0,(y+min(0f,uy)+min(0f,vy)).toInt())
            val y1=min(h,1+(y+max(0f,uy)+max(0f,vy)).toInt())
            val data=if(snow) null else mat.pixels
            val flat=if(snow) 0xffdbe7f0.toInt() else mat.color
            for(j in y0 until y1){
                val dy=j+.5f-y
                for(i in x0 until x1){
                    val dx=i+.5f-x
                    val u=(dx*vy-dy*vx)*inv
                    val v=(ux*dy-uy*dx)*inv
                    if(u<0||u>=1||v<0||v>=1)continue
                    val k=j*w+i
                    val z=a[2]+(b[2]-a[2])*u+(c[2]-a[2])*v
                    if(z<depth[k])continue
                    depth[k]=z
                    pixels[k]=if(data==null) flat else data[(v*mat.height).toInt()*mat.width+(u*mat.width).toInt()]
                }
            }
        }
        for(o in model){
            currentCoroutineContext().ensureActive()
            val l=o.x-o.w/2;val r=l+o.w;val t=o.y+o.h;val f=o.z+o.d/2;val b=f-o.d
            val lt=cam.project(l,t,f);val rt=cam.project(r,t,f)
            val lb=cam.project(l,t,b);val rb=cam.project(r,t,b)
            face(lt,rt,cam.project(l,o.y,f),o.front)
            if(view.yaw>=0) face(rt,rb,cam.project(r,o.y,f),o.side)
            else face(lb,lt,cam.project(l,o.y,b),o.side)
            face(lb,rb,lt,o.roof,weather.sky=="snow" && t>.1f)
        }
        image.setPixels(pixels,0,w,0,0,w,h)
        val light=Paint()
        if(weather.sky=="rain"&&!view.quick){
            val rand=Random(371)
            for(i in 0 until 1350){
                val x=rand.nextFloat()*12-6
                val p=cam.project(x,0f,3.4f)
                val k=rand.nextFloat()
                light.color=if(x>4)0x30ff5444 else if(abs(x)<1.5f)0x356cd1ee else 0x34ffc97b
                light.alpha=((1-k)*rand.nextFloat()*48).toInt()
                val dx=p[0]+(rand.nextFloat()-.5f)*k*44
                val dy=p[1]+k*240
                canvas.drawRect(dx,dy,dx+rand.nextFloat()*16,dy+1.7f,light)
            }
        }
        for(k in -2..2){
            val p=cam.project(k*2.36f,3.5f,.75f)
            light.alpha=255
            light.shader=RadialGradient(p[0],p[1],78f,0x3dffe6a3,0x00ffdfa5,Shader.TileMode.CLAMP)
            canvas.drawCircle(p[0],p[1],78f,light)
        }
        light.shader=shade
        canvas.drawRect(bounds,light)
        return StoreFrame(image,cam.sign(-5.42f,8.39f,-.5f,10.84f,3.06f),
            cam.sign(-3.66f,3.148f,.49f,7.32f,.51f),weather)
    }

    override fun line(line:WordLyricLine,next:String,until:Long,width:Float,height:Float,font:Float,lyricFace:Typeface):SceneLine {
        // Projected signs use their own local coordinates. Block fits wrapped lines inside the sign.
        val textScale = (font / 28f).coerceIn(.5f,1.45f)
        val current=Block(line.text,155f*textScale,966f,276f,Layout.Alignment.ALIGN_CENTER,lyricFace,1f,false)
        val upcoming=Block(next,106f*textScale,976f,141f,Layout.Alignment.ALIGN_CENTER,lyricFace,1f,false)
        val zoom=min(width/450f,height/727f)
        val left=(width-450*zoom)/2
        val top=(height-790*zoom)*.45f
        return SceneLine { c,now,resting,reduced ->
            val f=frame ?: return@SceneLine
            val progress=linePhase(now,line.startMs,until)
            c.save()
            paint.color=Color.WHITE
            c.translate(left,top)
            c.scale(zoom,zoom)
            paint.shader=f.shader
            c.drawRect(-left/zoom,-top/zoom,(width-left)/zoom,(height-top)/zoom,paint)
            paint.shader=null
            c.save()
            c.concat(f.top)
            if (!resting) {
                current.paint(c,500f,150f,0xff8199ad.toInt())
                c.clipRect(0f,0f,1000*progress,300f)
                current.ink.setShadowLayer(12f,0f,0f,0xffffbf78.toInt())
                current.paint(c,500f,150f,0xfffff1c6.toInt())
                current.ink.clearShadowLayer()
            } else {
                paint.color=0xffffce8a.toInt()
                for(i in 0..2)c.drawCircle(450f+50*i,150f,11f,paint)
            }
            c.restore()
            c.save()
            c.concat(f.door)
            c.scale(1f,2f)
            upcoming.paint(c,500f,75f,0xffffb449.toInt())
            c.restore()
            val snowy=f.weather.sky=="snow"
            if(!reduced && (snowy || f.weather.sky=="rain")){
                val t=now.coerceAtLeast(0)/1000f
                paint.color=if(snowy)0xb2eaffff.toInt() else 0x55aaefff
                paint.strokeWidth=.83f
                for (i in 0 until 100){
                    val v=.3f+particles[i*3]*.8f
                    val y=(particles[i*3+1]*850+t*(if(snowy)48 else 428)*v)%850-32
                    val x=((particles[i*3+2]*520-t*f.weather.wind*v*(if(snowy).67f else 3.5f))%520+520)%520-35
                    if(snowy)c.drawCircle(x+sin(t+i)*11,y,v*2.1f,paint)
                    else {
                        streaks[i*4]=x;streaks[i*4+1]=y
                        streaks[i*4+2]=x-f.weather.wind*.11f;streaks[i*4+3]=y+v*12
                    }
                }
                if(!snowy)c.drawLines(streaks,paint)
            }
            c.restore()
        }
    }
}

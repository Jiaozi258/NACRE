package com.asmrhelper.ui.theme

import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import com.asmrhelper.R
import kotlin.math.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

// Only nodpi resources. Multiple tabs may show the same full-size background.
private val backdrops = mutableMapOf<Int, java.lang.ref.WeakReference<ImageBitmap>>()

@Composable
private fun sharedBackdrop(@androidx.annotation.DrawableRes id: Int): ImageBitmap {
    val resources = LocalContext.current.resources
    return remember(resources,id) {
        backdrops[id]?.get() ?: android.graphics.BitmapFactory.decodeResource(resources,id)
            .asImageBitmap().also { backdrops[id] = java.lang.ref.WeakReference(it) }
    }
}

@Composable
internal fun Modifier.sceneBackdrop(style: ThemeStyle=Style, subdued:Boolean=false, preview:Boolean=false,
                                    water:Boolean=false, beat:State<Float>?=null, running:Boolean=true):Modifier {
    if(!style.illustrated)return background(if(style==ThemeStyle.PEARL) LocalThemeColors.current.background else DarkBackground)
    val look=LocalAppearance.current
    val clock=if(!preview&&!LowMotion&&look.animatedScenes)sceneTime(running && !modalVisible) else null
    val image=when(style) {
        ThemeStyle.GLASS->sharedBackdrop(R.drawable.jelly)
        ThemeStyle.ACID->null
        else->sharedBackdrop(R.drawable.theme_scenes)
    }
    val vapor=if(clock!=null && style==ThemeStyle.VAPOR && image!=null)rememberVapor(image) else null
    val choice=look.motion["season"]
    val season=if(choice==4)when(java.time.LocalDate.now().monthValue){
        in 3..5->1;in 6..8->0;in 9..11->2;else->3
    } else choice
    val tint = if (preview) null else ThemePreset.entries.getOrNull(look.tint)
    val fill=style.colors().background
    return drawWithCache {
        val w=size.width
        val h=size.height
        val dst=IntSize(w.roundToInt(),h.roundToInt())
        val wash = tint?.let {
            Brush.linearGradient(listOf(it.accent.copy(.32f), it.accent.copy(.12f), it.accentVariant.copy(.30f)))
        }
        val acid=if(style==ThemeStyle.ACID)AcidModel() else null
        val jelly=style==ThemeStyle.GLASS
        val paper=style==ThemeStyle.FRESH
        val curtain=Brush.verticalGradient(when{
            jelly && water->listOf(fill.copy(.38f),Color.Transparent,fill.copy(.35f),Color.Transparent)
            jelly->listOf(fill.copy(.47f),Color.Transparent,fill.copy(.38f),fill.copy(.91f),fill.copy(.70f))
            paper->listOf(fill.copy(.08f),fill.copy(.56f),fill.copy(.20f))
            else->listOf(fill.copy(.22f),Color.Transparent,fill.copy(.14f))
        })
        val veil=Brush.verticalGradient(0f to fill.copy(.48f),.25f to fill.copy(.65f),.68f to fill.copy(.79f),1f to fill.copy(.54f))
        val scan=Path().apply {
            if(style==ThemeStyle.VAPOR){
                var y=0f
                while(y<h){moveTo(0f,y);lineTo(w,y);y+=2.dp.toPx()}
            }
        }
        val waterMesh=if(jelly && water && clock!=null) FloatArray(2*25*33) else null
        val fish=Path().apply {
            moveTo(-1f,0f);quadraticTo(.12f,-.86f,1f,0f);quadraticTo(.12f,.78f,-1f,0f)
            lineTo(-1.48f,-.38f);lineTo(-1.48f,.37f);close()
        }
        onDrawBehind {
            if(w<1 || h<1)return@onDrawBehind
            val t=clock?.floatValue?:0f
            val bass=if(clock==null)0f else beat?.value?:0f
            drawRect(fill)
            clipRect {
                when {
                    jelly && image!=null->{
                        val src=IntOffset(if(water)image.width/2+2 else 2,0)
                        val sz=IntSize(image.width/2-4,image.height)
                        if(waterMesh!=null){
                            val bmp=image.asAndroidBitmap()
                            // Draw the lake through a moving refraction mesh, anchored above the water.
                            for(j in 0..32)for(i in 0..24){
                                val k=(j*25+i)*2
                                val u=i/24f
                                val v=j/32f
                                waterMesh[k]=w*(u*2-1)
                                val ripple=exp(-((v-.625f)*20).pow(2))
                                waterMesh[k+1]=h*(v+ripple*sin(13*u-t*1.35f)*(.009f+bass*.014f))
                            }
                            drawContext.canvas.nativeCanvas.drawBitmapMesh(bmp,24,32,waterMesh,0,null,0,null)
                        } else drawImage(image,src,sz,IntOffset.Zero,dst)
                        drawRect(curtain)
                        if(water){
                            repeat(3){i->
                                val u=if(clock==null).27f+.21f*i else (t*(.028f+.005f*i)+i*.337f)%1.26f-.13f
                                val x=w*(if(i==1)1-u else u)
                                val y=h*(.817f+.052f*i+.019f*sin(t+i*2))
                                val r=w*(.036f+.006f*i)
                                withTransform({
                                    translate(x,y)
                                    rotate(7*sin(t*2.4f+i),Offset.Zero)
                                    scale(if(i==1)-r else r,r,Offset.Zero)
                                }){
                                    drawPath(fish,Color(0xFFFF9635))
                                    drawLine(Color.White.copy(.75f),Offset(.2f,-.35f),Offset(.2f,.32f),.18f)
                                    drawCircle(Color(0xFF214558),.09f,Offset(.64f,-.04f))
                                }
                            }
                        }
                        repeat(if(water)10 else 6){i->
                            val y=h*(1.08f-((i*.246f+.13f+t*(.022f+.003f*i))%1.21f))
                            val x=w*((if(i%2==0).12f else .88f)+.065f*sin(t*.66f+i*7))
                            val p=Offset(x,y)
                            val r=w*(.015f+.014f*(i%4))*(1+bass*.10f)
                            val lens=Path().apply{addOval(Rect(p,r))}
                            clipPath(lens){scale(1.16f,1.16f,p){drawImage(image,src,sz,IntOffset.Zero,dst,alpha=.76f)}}
                            drawCircle(Brush.radialGradient(0f to Color.White.copy(.12f),.74f to Color.Transparent,
                                .93f to Color.Cyan.copy(.28f),1f to Color.White.copy(.91f),center=p,radius=r),r,p)
                            drawArc(Color.White.copy(.9f),208f,64f,false,p-Offset(r*.85f,r*.85f),Size(r*1.7f,r*1.7f),style=Stroke(r*.085f))
                            drawCircle(Color.White,r*.11f,p-Offset(r*.28f,r*.52f))
                        }
                    }
                    paper && image!=null->{
                        drawImage(image,IntOffset(514,0),IntSize(508,1024),IntOffset.Zero,dst)
                        drawRect(curtain)
                        val leaf=when(season){1->Color(0xFFF49EAC);2->Color(0xFFD4642C);3->Color(0xFFD3E4EA);else->Color(0xFF80A638)}
                        repeat(16){i->
                            val angle=i*2.4f
                            val p=Offset(w*(.62f+.28f*cos(angle)+.023f*sin(t+i)),
                                h*(.073f+.073f*sin(angle)+.016f*cos(i+t*.8f)))
                            val r=w*(.023f+.007f*(i%3))
                            rotate(i*37f+18*sin(t*1.3f+i*.3f),p) {
                                repeat(if(season==1)5 else 7){j->
                                    rotate(j*(if(season==1)72f else 29f)-88f,p){
                                        drawOval(leaf.copy(.72f),p-Offset(.17f*r,0f),Size(.34f*r,r*(1+.11f*sin(t+i))))
                                        drawLine(Color.White.copy(.36f),p,p+Offset(0f,r*.8f),r*.035f)
                                    }
                                }
                            }
                        }
                        repeat(10){i->
                            val u=(i*.37f+t*(.034f+.002f*i))%1f
                            val r=(3+i%4).dp.toPx()
                            val p=Offset(w*((i*.618f)%1f+.088f*sin(u*7+i)),h*u)
                            rotate(t*45+i*83f,p){drawOval(leaf.copy(.65f),p-Offset(r,r*.5f),Size(2*r,r))}
                        }
                        repeat(4){i->
                            val p=Offset(w*(.18f+i*.24f+.17f*sin(t*.25f+i)),h*(.899f+.015f*i))
                            drawCircle(Brush.radialGradient(listOf(Color.White.copy(.49f),Color.Transparent),p,w*.27f),w*.27f,p)
                        }
                    }
                    acid!=null -> acid.paint(this,t,bass)
                    image!=null->{
                        if(vapor!=null)vapor.render(drawContext.canvas.nativeCanvas,w,h,t)
                        else drawImage(image,IntOffset(1026,0),IntSize(508,1024),IntOffset.Zero,dst)
                        drawRect(curtain)
                        drawPath(scan,Color.Black.copy(.10f),style=Stroke(1f))
                    }
                }
                if(subdued)drawRect(veil)
                wash?.let { drawRect(it) }
            }
        }
    }
}

private class AcidModel {
    private class Face(val i:Int,var z:Float=0f)
    private val faces=Array(36*12){Face(it)}
    private val xyz=FloatArray(faces.size*3)
    private val path=Path()
    private val depthOrder = Comparator<Face> { a, b -> a.z.compareTo(b.z) }
    fun paint(d:DrawScope,t:Float,bass:Float) = with(d) {
        val span=min(size.width,size.height*.57f)
        val p=Offset(size.width*.5f,size.height*.182f)
        val az=t*.41f
        val tilt=.94f+.28f*sin(t*.81f)
        fun orbit(front:Boolean) {
            path.reset()
            for(i in 0..54){
                val a=(if(front)0f else 3.14159f)+i*3.14159f/54
                val x=p.x+span*.411f*cos(a)
                val y=p.y+span*(.101f*sin(a)-.081f*cos(a))
                if(i==0)path.moveTo(x,y)else path.lineTo(x,y)
            }
            drawPath(path,Color(0xFFBC55FF),style=Stroke(span*.006f))
        }
        orbit(false)
        for(i in faces.indices) {
            val u=i.div(12)*.174533f
            val v=i.rem(12)*.523599f+t*.75f
            val radius=.236f+.077f*cos(v)+.018f*sin(3*u+t)+.036f*bass
            val x=radius*cos(u)
            val y=radius*sin(u)
            val z=.077f*sin(v)+.033f*sin(3*u-t)
            val depth=y*sin(tilt)+z*cos(tilt)
            val vertical=y*cos(tilt)-z*sin(tilt)
            val k=span/(1.11f-depth)
            xyz[i*3]=p.x+k*(x*cos(az)-vertical*sin(az))
            xyz[i*3+1]=p.y+k*(x*sin(az)+vertical*cos(az))*.80f
            xyz[i*3+2]=depth
        }
        fun next(i:Int)=if(i%12==11)i-11 else i+1
        fun vertex(i:Int){path.lineTo(xyz[i*3],xyz[i*3+1])}
        for(face in faces) {
            val i=face.i
            val j=(i+12)%faces.size
            face.z=(xyz[i*3+2]+xyz[next(i)*3+2]+xyz[j*3+2]+xyz[next(j)*3+2])*.25f
        }
        faces.sortWith(depthOrder)
        for(face in faces) {
            val i=face.i
            val j=(i+12)%faces.size
            path.reset();path.moveTo(xyz[i*3],xyz[i*3+1])
            vertex(next(i));vertex(next(j));vertex(j);path.close()
            drawPath(path,Color(0xFF0C0910))
            drawPath(path,if(face.z>0)Color(0xFFE6FF00)else Color(0xFF78A718),style=Stroke(span*.0022f))
        }
        orbit(true)
        val theta=t*1.25f
        val o=p+Offset(.411f*span*cos(theta),span*(.101f*sin(theta)-.081f*cos(theta)))
        path.reset()
        for(i in 0..15){
            val a=theta+i*.392699f
            val r=span*(if(i%2==0).052f else .014f)
            val x=o.x+r*cos(a);val y=o.y+r*sin(a)
            if(i==0)path.moveTo(x,y)else path.lineTo(x,y)
        }
        path.close();drawPath(path,Color(0xFF39FF14))
    }
}

@Composable
internal fun Modifier.pageBackground(): Modifier =
    if (Ios) iosPage() else if (Illustrated) background(DarkBackground).sceneBackdrop(subdued = true) else background(DarkBackground)

// Read only in the draw pass so artwork and cached paths stay intact.
@Composable
private fun sceneTime(running:Boolean): FloatState {
    val time = remember { mutableFloatStateOf(0f) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner,running) {
        if (!running) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = withFrameNanos { it }
            while (true) {
                delay(32)
                withFrameNanos {
                    time.floatValue += ((it - last) / 1e9f).coerceIn(0f, .1f)
                    last = it
                }
            }
        }
    }
    return time
}


@Composable
internal fun bassMotion(vm:com.asmrhelper.ui.play.PlayViewModel):State<Float>? {
    if(!Illustrated || !LocalAppearance.current.animatedScenes || LowMotion) return null
    val input = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val value = remember(vm){mutableFloatStateOf(0f)}
    LaunchedEffect(vm,input) {
        input.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            vm.meterFrames.collect {
                val target = ((it?.energy?.get(0) ?: 0f)*2f).coerceAtMost(1f)
                value.floatValue += (target-value.floatValue)*(if(target>value.floatValue) .74f else .15f)
                if(it==null)value.floatValue=0f
            }
        }
    }
    return value
}

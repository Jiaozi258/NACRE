package com.asmrhelper.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.asmrhelper.ui.theme.*
import kotlin.math.*

import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import com.asmrhelper.ui.theme.AppWindow as Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val navy=Color(0xff142837)
private val sand=Color(0xffffe4ac)
private val darkInk=Color(0xff42251e)
private val teal=Color(0xff80dfc6)

internal fun portraitPath(id: Int, mood: String): String {
    val expression = when (mood) {
        "happy", "sad" -> mood
        else -> "normal"
    }
    return "portraits/${id}_$expression"
}

@Composable
internal fun TownPortrait(id: Int, mood: String, modifier: Modifier) {
    TownFrame(
        path = portraitPath(id, mood),
        modifier = modifier.clip(RoundedCornerShape(10.dp)),
        sample = 2,
        owner = "portrait/$id",
        description = residents[id].name
    )
}

@Composable
internal fun PearlTown(close:()->Unit,play:(MiniGame)->Unit) {
    val prefs=townPrefs()
    var active by rememberSaveable { mutableIntStateOf(-1) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var focus by remember {mutableIntStateOf(0)}
    var all by rememberSaveable {mutableStateOf(false)}
    val life=LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(life) {
        life.repeatOnLifecycle(Lifecycle.State.RESUMED){while(isActive){now=LocalDateTime.now();delay(30000)}}
    }
    Column(Modifier.fillMaxSize().background(navy).systemBarsPadding()){
        Row(Modifier.fillMaxWidth().padding(horizontal=8.dp).iosGlass(26.dp,inset=true),verticalAlignment=Alignment.CenterVertically){
            TextButton(onClick=close){Text("‹ 返回",color=sand)}
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                Text("珍珠小镇",color=sand,fontWeight=FontWeight.Bold,fontSize=18.sp)
                Text(now.format(DateTimeFormatter.ofPattern("MM.dd   HH:mm")),fontSize=12.sp,color=teal)
            }
            TextButton(onClick={all=!all;focus++}){Text(if(all)"近看" else "全景",color=sand)}
        }
        Box(Modifier.weight(1f).fillMaxWidth()){
            TownMap(Modifier.fillMaxSize(),all,focus,now,active<0){active=it}
            SkyLayer(weather(now),active<0)
        }
        Text("点居民或店铺交谈  ·  拖动地图，双指缩放",fontSize=12.sp,color=teal,
            modifier=Modifier.align(Alignment.CenterHorizontally).padding(top=8.dp))
        LazyRow(contentPadding=PaddingValues(10.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            val order=listOf(4,0,1,2,3,5,6,7,8)
            items(order.size){i->
                val id=order[i]
                Column(Modifier.clip(RoundedCornerShape(11.dp)).background(Color(0xff264353))
                    .clickable{active=id}.padding(9.dp,5.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    Text(residents[id].name,color=sand,fontWeight=FontWeight.Bold,fontSize=14.sp)
                    Text(residents[id].activity,color=Color.White,fontSize=12.sp)
                }
            }
        }
    }
    if(active>=0) key(active) {
        val id=active
        val npc=residents[id]
        var speech by rememberSaveable(stateSaver=androidx.compose.runtime.saveable.listSaver<Speech,String>(
            save={listOf(it.text,it.mood,it.asking.toString())},restore={Speech(it[0],it[1],it[2].toBoolean())}
        )) { mutableStateOf(talk(prefs,id,LocalDateTime.now(),true)) }
        val quiet=LowMotion
        var shown by remember(speech){mutableIntStateOf(if(quiet)speech.text.length else 0)}
        LaunchedEffect(speech,quiet){
            if(quiet)shown=speech.text.length
            while(shown<speech.text.length){
                val c=speech.text[shown++]
                delay(if(c in "。！？…")120L else if(c in "，、")60L else 26L)
            }
        }
        fun more(){
            if(shown<speech.text.length)shown=speech.text.length
            else speech=talk(prefs,id,LocalDateTime.now(),false)
        }
        Dialog(onDismissRequest={active=-1}){
            Column(Modifier.fillMaxWidth().iosEntrance().clip(RoundedCornerShape(20.dp)).background(sand).iosGlass(20.dp,main=true)
                .verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    TownPortrait(id,speech.mood,Modifier.size(108.dp))
                    Column(Modifier.padding(start=14.dp)) {
                        Text(npc.name,color=darkInk,fontSize=21.sp,fontWeight=FontWeight.Bold)
                        Text(npc.place,color=Color(0xff794329),fontSize=14.sp)
                    }
                }
                Text(speech.text.take(shown),Modifier.fillMaxWidth().heightIn(min=78.dp).clickable {
                    more()
                },color=darkInk,fontSize=17.sp,lineHeight=26.sp)
                if(speech.asking)replies(id).forEachIndexed {i,label->
                    OutlinedButton(onClick={speech=answer(prefs,id,i,LocalDateTime.now())},modifier=Modifier.fillMaxWidth()){
                        Text(label,color=darkInk)
                    }
                }
                npc.game?.let { game ->
                    Button(onClick={active=-1;play(game)},Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=navy)){
                        Text("一起玩 · "+npc.activity,color=sand)
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    TextButton(onClick={active=-1}){Text("回小镇",color=darkInk)}
                    TextButton(onClick={more()}){Text("再聊聊  ›",color=darkInk)}
                }
            }
        }
    }
}

internal fun townTarget(x:Float,y:Float):Int? {
    val nearest=residents.indices.minByOrNull {hypot(x-residents[it].x,y-residents[it].y)}?:return null
    if(hypot(x-residents[nearest].x,y-residents[nearest].y)<46)return nearest
    return when {
        y in 60f..250f && x in 68f..718f ->8
        y in 65f..250f && x in 867f..1290f ->6
        y in 340f..532f && x in 100f..397f ->0
        y in 449f..556f && x in 539f..736f ->4
        y in 353f..542f && x in 970f..1263f ->2
        y in 690f..900f && x in 62f..375f ->5
        y in 679f..926f && x in 570f..668f ->3
        y in 683f..906f && x in 944f..1256f ->7
        x in 69f..153f && y in 529f..601f ->1
        else -> null
    }
}

@Composable
private fun TownMap(modifier:Modifier,all:Boolean,focus:Int,now:LocalDateTime,active:Boolean,select:(Int)->Unit){
    val art=rememberTownArt("map")
    val prefs=townPrefs()
    val boat=prefs.getBoolean("boat",false)
    val spooky=now.monthValue==10 && now.dayOfMonth==31
    val life=LocalLifecycleOwner.current.lifecycle
    val time=remember { mutableFloatStateOf(0f) }
    val quiet=LowMotion
    LaunchedEffect(active,quiet,life,art){
        if(!quiet && active && art!=null) life.repeatOnLifecycle(Lifecycle.State.RESUMED){
            val start=android.os.SystemClock.elapsedRealtime()-(time.floatValue*1000).toLong()
            while(isActive){time.floatValue=(android.os.SystemClock.elapsedRealtime()-start)/1000f;delay(50)}
        }
    }
    BoxWithConstraints(modifier.clipToBounds(),contentAlignment=Alignment.Center){
        if(art==null){CircularProgressIndicator(color=sand);return@BoxWithConstraints}
        val w=constraints.maxWidth.toFloat()
        val h=constraints.maxHeight.toFloat()
        val fit=min(w/1337,h/1176).coerceAtLeast(.01f)
        val fill=max(w/1337,h/1176)
        val viewSaver=androidx.compose.runtime.saveable.listSaver<Offset,Float>(
            save={listOf(it.x,it.y)},restore={Offset(it[0],it[1])})
        var scale by rememberSaveable(w,h,focus){mutableFloatStateOf(if(all)fit else fill)}
        var center by rememberSaveable(w,h,focus,stateSaver=viewSaver){mutableStateOf(Offset(668.5f,588f))}
        val latest by rememberUpdatedState(select)
        Canvas(Modifier.fillMaxSize().pointerInput(w,h,focus){
            detectTransformGestures { pt,pan,zoom,_ ->
                val mid=Offset(w/2,h/2)
                val old=scale
                scale=(scale*zoom).coerceIn(fit,fill*2.75f)
                val candidate=center+(pt-mid)/old-(pt-mid+pan)/scale
                val dx=min(w/(2*scale),668.5f)
                val dy=min(h/(2*scale),588f)
                center=Offset(candidate.x.coerceIn(dx,1337f-dx),candidate.y.coerceIn(dy,1176f-dy))
            }
        }.pointerInput(w,h,focus){
            detectTapGestures { pt ->
                val tap=(pt-Offset(w/2,h/2))/scale+center
                townTarget(tap.x,tap.y)?.let(latest)
            }
        }){
            val s=scale
            withTransform({
                translate(w/2-center.x*s,h/2-center.y*s)
                scale(s,s,Offset.Zero)
            }){
                drawImage(art,IntOffset.Zero,IntSize(art.width,art.height),IntOffset.Zero,IntSize(1337,1176),filterQuality=FilterQuality.Low)
                clipRect(0f,0f,1337f,1176f){
                    val t=if(quiet)0f else time.floatValue
                    if(!quiet)seaBreeze(art,t)
                    clockFace(now)
                    townLife(t,now.hour,quiet)
                    if(boat) {
                        val y=672f+8*sin(t)
                        drawLine(Color.White,Offset(802f,y),Offset(811f,y+6),4f)
                        drawLine(Color.White,Offset(811f,y+6),Offset(822f,y),4f)
                        drawLine(Color.White,Offset(811f,y+4),Offset(811f,y-8),3f)
                    }
                    if(now.hour==3 && now.minute==33)drawCircle(sand,32f,Offset(615f,743f),alpha=.38f+.26f*cos(t*2))
                    if(spooky)for(r in residents)drawCircle(Color(0xffff751c),5f,Offset(r.x+18f,r.y.toFloat()))
                }
            }
        }
    }
}

// Coordinates are in the approved 1337 x 1176 painting, before viewport scaling.
private fun DrawScope.clockFace(now:LocalDateTime){
    val pivot=Offset(1111f,422f)
    val ink=Color(0xff41252c)
    drawCircle(Color(0xffffe6af),16.5f,pivot)
    fun hand(turn:Double,length:Float){
        val a=turn*2*PI
        drawLine(ink,pivot,pivot+Offset(sin(a).toFloat(),-cos(a).toFloat())*length,2.3f)
    }
    hand(now.minute/60.0,15f)
    hand((now.hour+now.minute/60.0)/12,10f)
    drawCircle(ink,2f,pivot)
}

private fun DrawScope.seaBreeze(art:ImageBitmap,t:Float){
    // Sample narrow bands from open water only. Keep dock pilings and shoreline fixed.
    fun shift(x:Int,y:Int,w:Int,h:Int,dx:Int,dy:Int){
        if(dx==0 && dy==0)return
        drawImage(art,IntOffset(x,y),IntSize(w,h),IntOffset(x+dx,y+dy),IntSize(w,h),
            filterQuality=FilterQuality.Low)
    }
    for(y in 1086..1170 step 5){
        val dx=(sin(y*.14f+t*2)*2).roundToInt()
        shift(2,y,90,5,dx,0)
        shift(386,y,72,5,dx,0)
        shift(714,y,260,5,dx,0)
    }
    shift(300,1050,85,95,0,(2*sin(1.9f*t)).roundToInt())
    shift(978,1052,68,93,0,(2*sin(2.2f*t+1)).roundToInt())
    for(i in 0..2){
        val x=if(i==0)800 else if(i==1)797 else 821
        val y=if(i==0)106 else if(i==1)387 else 750
        shift(x-12,y-13,26,24,sin(2*t+i).roundToInt(),cos(t*2.4f+i).roundToInt())
    }
    for(i in 0..8){
        val f=(t*1.1f+i/9f)%1
        val spot=Offset(925f+9*sin(4*t+i),226-29*f)
        drawRect(Color(0xffffcf56),spot,androidx.compose.ui.geometry.Size(2.5f,3.5f),alpha=1-f)
    }
}

private val lanterns=listOf(Offset(156f,444f),Offset(343f,444f),Offset(566f,424f),Offset(731f,424f),
    Offset(878f,489f),Offset(586f,581f),Offset(739f,581f),Offset(887f,582f),Offset(1203f,580f),
    Offset(617f,743f),Offset(991f,821f),Offset(1216f,822f),Offset(917f,219f))

private fun DrawScope.townLife(t:Float,hour:Int,quiet:Boolean){
    val night=hour<6||hour>=19
    if(night)drawRect(Color(0xff122459),size=androidx.compose.ui.geometry.Size(1337f,1176f),alpha=.38f)
    else if(hour in 17..18) drawRect(Color(0xffec7d39),size=androidx.compose.ui.geometry.Size(1337f,1176f),alpha=.12f)
    for(i in lanterns.indices){
        val pulse=(if(night).95f else .36f)+.05f*sin(3*t+i)
        val a=lanterns[i]
        drawCircle(Color(0xffffbb44),22f,a,alpha=pulse*.14f)
        drawCircle(Color(0xffffd16a),13f,a,alpha=pulse*.26f)
        drawCircle(Color(0xfffff1ad),6f,a,alpha=pulse*.74f)
    }
    if(quiet)return
    drawCircle(Color(0xfffff7ce),19f,Offset(646f,517f),alpha=.15f+.12f*sin(t*2))
    if(night){
        val beam=(t*.23f)%1f
        val dx=cos(beam*2*PI).toFloat()
        drawLine(Color(0xfffef1a7),Offset(616f,750f),Offset(616+230*dx,757f),13f,alpha=.12f*abs(dx))
    }
    for(i in 0..108){
        val y=if(i<50) (i*63f+t*21f)%1020 else 1074+(i*37f+t*6)%101
        if(i<50 && (y in 259f..334f||y in 543f..621f||y in 888f..968f))continue
        val x=if(i<50)806+12*cos(y*.008f)+10*sin(i*2f) else (i*53f+7*sin(t+i))%1337
        if(i>=50 && (x in 86f..313f||x in 451f..732f||x in 953f..1285f))continue
        drawLine(Color.White,Offset(x,y),Offset(x+6+i%9,y),2f,alpha=.35f+.29f*sin(t*3+i))
    }
    for(i in 0..11){
        val phase=(t*.47f+i/12f)%1
        val x=646+(if(i%2==0)1 else -1)*phase*48
        val y=516-45*phase+68*phase*phase
        drawCircle(Color.White,2.4f,Offset(x,y),alpha=1-phase*.78f)
        val chimney=if(i%2==0)279 else 920
        drawCircle(Color.White,4+phase*6,Offset(chimney+phase*14+sin(i+t)*3,42-phase*42),alpha=.47f*(1-phase))
    }
    for(i in 0..17){
        val phase=(t*.22f+i*.117f)%1
        val x=120+i*64+18*sin(t+i)+phase*24
        val y=(if(i%2==0)286 else 606)+phase*164
        drawLine(if(night) Color(0xffffe46d) else Color(0xffffbbd0),Offset(x,y),Offset(x+4,y+3*sin(i+t*4)),3f,
            alpha=sin(phase*PI.toFloat()).coerceIn(0f,1f))
    }
    for(i in residents.indices){
        val npc=residents[i]
        val phase=(t*.18f+i*.37f)%1
        if(phase<.23f){
            val x=npc.x.toFloat()
            val y=npc.y-25-11*phase
            val a=sin(phase/.23f*PI.toFloat()).coerceIn(0f,1f)
            drawCircle(navy,9f,Offset(x,y),alpha=a)
            for(j in -1..1)drawCircle(sand,1.5f,Offset(x+j*4,y),alpha=a)
        }
    }
}

@Composable
internal fun BoxScope.SkyLayer(sky:Int,active:Boolean=true){
    val quiet=LowMotion
    val life=LocalLifecycleOwner.current.lifecycle
    val frame=remember {mutableFloatStateOf(0f)}
    LaunchedEffect(quiet,life,sky,active){
        if(!quiet && active && sky in listOf(2,3,5))life.repeatOnLifecycle(Lifecycle.State.RESUMED){
            while(isActive){frame.floatValue+=.06f;delay(60)}
        }
    }
    Canvas(Modifier.matchParentSize()){
        val t=frame.floatValue
        if(sky!=0)drawRect(if(sky>=4)Color.White else Color(0xff1c2948),alpha=when(sky){3->.33f;4->.26f;else->.13f})
        if(sky==2||sky==3||sky==5)for(i in 1..80){
            val snow=sky==5
            val y=(i*.647f+t*(if(snow).13f else .8f))%1*size.height
            val x=(i*.331f%1)*size.width+sin(t+i)*12f
            if(snow)drawCircle(Color.White,2.5f,Offset(x,y),alpha=.67f)
            else drawLine(Color(0xffd9f6ff),Offset(x,y),Offset(x-4,y+16),1.5f,alpha=.48f)
        }
    }
}

package com.asmrhelper.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.asmrhelper.ui.theme.*
import kotlin.math.*

import android.content.SharedPreferences
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlinx.coroutines.*

internal data class Resident(val name:String,val place:String,val game:MiniGame?,val activity:String,val x:Int,val y:Int)
internal val residents=listOf(
    Resident("怡","中餐厅",MiniGame.XIANGQI,"中国象棋",227,543),
    Resident("秋","门前棋摊",MiniGame.GOMOKU,"五子棋",163,571),
    Resident("Jason","钟楼图书馆",MiniGame.CHESS,"国际象棋",1040,558),
    Resident("Arthur","灯塔码头",MiniGame.MINESWEEPER,"扫雷",630,958),
    Resident("小珠","珍珠广场",null,"向导",647,577),
    Resident("Winston","街机厅",MiniGame.GAME_2048,"2048",174,909),
    Resident("Ashe","铁匠铺",MiniGame.TOWER,"地下城",1036,266),
    Resident("Luna","月牙剧场",MiniGame.BUCKSHOT,"恶魔轮盘",1163,926),
    Resident("Harry","北岸农场",MiniGame.FARM,"种田",287,242)
)
@Composable
internal fun townPrefs():SharedPreferences {
    val prefs=LocalContext.current.getSharedPreferences("pearl_town_v1",0)
    return remember(prefs){ prefs.also(::migrateBonds) }
}

internal fun migrateBonds(p:SharedPreferences){
    if(p.getBoolean("cap60",false))return
    val e=p.edit()
    for(i in residents.indices) e.putInt("bond$i",p.getInt("bond$i",0).coerceIn(0,60))
    e.putBoolean("cap60",true).apply()
}
internal fun bondAfter(value:Int,add:Int=2)=(value.coerceIn(0,60)+add).coerceIn(0,60)
internal fun SharedPreferences.finishRound(id:Int,result:Int=0,score:Int=0) {
    val streak=getInt("streak$id",0)
    val best=getInt("best$id",0)
    edit().putInt("bond$id",bondAfter(getInt("bond$id",0))).putBoolean("played$id",true)
        .putInt("streak$id",if(result*streak>0)streak+result else result)
        .putInt("rounds$id",getInt("rounds$id",0)+1)
        .putBoolean("record$id",score>best).putInt("best$id",maxOf(score,best)).apply()
}
@Composable
internal fun TownResult(id:Int,ended:Boolean,result:Int=0,score:Int=0) {
    val prefs=townPrefs()
    var counted by rememberSaveable { mutableStateOf(false) }
    SideEffect {
        if(!ended) counted=false
        else if(!counted){ counted=true;prefs.finishRound(id,result,score) }
    }
}

@Composable
internal fun gameSkin(id:Int):Boolean {
    val prefs=townPrefs()
    if(!prefs.getBoolean("gift$id",false))return false
    var on by rememberSaveable { mutableStateOf(prefs.getBoolean("skin$id",true)) }
    Text((if(on)"◆ " else "◇ ")+rewardNames[id]+"  ·  "+if(on)"换回原色" else "启用",
        color=LocalAccentColor.current,fontSize=13.sp,modifier=Modifier.clickable{
            on=!on;prefs.edit().putBoolean("skin$id",on).apply()
        }.padding(vertical=7.dp))
    return on
}

// A reserved footer, never a dialog over the board. One line per milestone per round.
@Composable
internal fun Sideline(id:Int,stage:Int,vararg lines:String) {
    var seen by rememberSaveable(id){ mutableIntStateOf(0) }
    var said by rememberSaveable(id){ mutableIntStateOf(-1) }
    LaunchedEffect(stage){
        if(stage<0){ seen=0;said=-1 }
        else if(stage>0 && stage<=lines.size && seen and (1 shl stage)==0){
            seen=seen or (1 shl stage)
            said=stage-1
        }
    }
    LaunchedEffect(said){ if(said>=0){ delay(4600);said=-1 } }
    val text=lines.getOrNull(said)
    Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
        TownPortrait(id,when { text==null->"normal";text.startsWith("~")->"sad";else->"happy" },Modifier.size(52.dp))
        Column(Modifier.weight(1f).padding(start=10.dp)){
            Text(residents[id].name,color=LocalAccentColor.current,fontWeight=FontWeight.Bold,fontSize=13.sp)
            if(text!=null) Text(text.removePrefix("~"),fontSize=14.sp,lineHeight=19.sp,color=TextPrimary)
        }
    }
}

@Composable
internal fun rememberTownArt(name:String,sample:Int=1,owner:String=name):ImageBitmap? {
    val assets=LocalContext.current.assets
    // Keep this actor's previous expression visible until the requested one arrives.
    // A different character or enemy gets a fresh slot. Nothing is cached on exit.
    var image by remember(owner,sample){ mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(owner,name,sample){
        image=withContext(Dispatchers.IO){
            assets.open("town/$name.png").use {
                BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply {inSampleSize=sample})?.asImageBitmap()
            }
        }
    }
    return image
}

@Composable
internal fun TownFrame(
    path: String,
    modifier: Modifier,
    sample: Int = 1,
    owner: String = path,
    description: String? = null
) {
    val bitmap = rememberTownArt(path, sample, owner)
    // Reserve the slot during IO. Fit both axes with a single scale factor.
    Box(modifier, contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = description,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                alignment = Alignment.Center,
                filterQuality = FilterQuality.Low
            )
        }
    }
}

@Composable
internal fun TownChoices(launch:(MiniGame)->Unit) {
    val prefs=townPrefs()
    var invite by remember { mutableStateOf(!prefs.getBoolean("invited",false)) }
    if(invite) {
        SideEffect { prefs.edit().putBoolean("invited",true).apply() }
        Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){
            TownPortrait(4,"normal",Modifier.size(88.dp))
            Text("要跟我去珍珠小镇逛逛吗？",color=TextPrimary,fontWeight=FontWeight.Bold)
            Text("直接玩也可以，只会错过镇里的部分对话和剧情。以后随时都能进镇。",color=TextSecondary,
                modifier=Modifier.padding(vertical=12.dp))
            if (Ios) com.asmrhelper.ui.components.AppButton(onClick={launch(MiniGame.TOWN)}) { Text("进入珍珠小镇") }
            else Button(onClick={launch(MiniGame.TOWN)}){Text("进入珍珠小镇")}
            TextButton(onClick={invite=false}){Text("直接玩游戏")}
        }
    } else Column{
        Text("珍珠小镇   ›",fontSize=19.sp,color=LocalAccentColor.current,fontWeight=FontWeight.Bold,
            modifier=Modifier.fillMaxWidth().clickable { launch(MiniGame.TOWN) }.padding(vertical=14.dp))
        HorizontalDivider()
        (residents.mapNotNull { it.game } + MiniGame.PIGEON).forEach { game ->
            val who=residents.firstOrNull { it.game==game }
            Row(Modifier.fillMaxWidth().clickable {launch(game)}.padding(vertical=13.dp)){
                Text(who?.activity ?: androidx.compose.ui.res.stringResource(com.asmrhelper.R.string.pigeon_game),color=TextPrimary,modifier=Modifier.weight(1f))
                Text(who?.name?:"经典",color=TextSecondary)
            }
        }
    }
}

@Composable
internal fun TownOptions(){
    val prefs=townPrefs()
    var tone by remember { mutableIntStateOf(prefs.getInt("tone",1)) }
    var pal by remember { mutableIntStateOf(prefs.getInt("pal",-1)) }
    Column(Modifier.padding(16.dp)){
        Text("珍珠小镇",fontWeight=FontWeight.Bold,color=TextPrimary)
        Row(verticalAlignment=Alignment.CenterVertically){
            Text("小珠语气",color=TextSecondary,modifier=Modifier.weight(1f))
            listOf("冷","中","暖").forEachIndexed { i,label ->
                TextButton(onClick={tone=i;prefs.edit().putInt("tone",i).apply()}){
                    Text(if(i==tone)"✓ $label" else label)
                }
            }
        }
        Text("ASMR 进度条伙伴",color=TextPrimary)
        Row(Modifier.horizontalScroll(rememberScrollState())){
            listOf(-1,4,0,7).forEach { i ->
                val enabled=i<0 || i==4 || prefs.getBoolean("gift$i",false)
                TextButton(enabled=enabled,onClick={pal=i;prefs.edit().putInt("pal",i).apply()}){
                    Text((if(pal==i)"✓ " else "")+(residents.getOrNull(i)?.name?:"关闭")+(if(enabled)"" else " · 未解锁"))
                }
            }
        }
    }
}

@Composable
internal fun ProgressPal(progress:Float) {
    val prefs=townPrefs()
    var id by remember { mutableIntStateOf(prefs.getInt("pal",-1)) }
    DisposableEffect(prefs){
        val listener=SharedPreferences.OnSharedPreferenceChangeListener { p,k -> if(k=="pal")id=p.getInt(k,-1) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {prefs.unregisterOnSharedPreferenceChangeListener(listener)}
    }
    val col=when(id){4->0;0->1;7->2;else->return}
    val image=rememberTownArt("pals",4)?:return
    val quiet=LowMotion
    var pose by remember { mutableIntStateOf(0) }
    LaunchedEffect(quiet){ if(!quiet)while(isActive){delay(kotlin.random.Random.nextLong(6100,13000));pose=1-pose} }
    Canvas(Modifier.fillMaxWidth().height(44.dp).offset(y=(-19).dp)){
        val side=44.dp.roundToPx()
        val x=((size.width-side)*progress.coerceIn(0f,1f)).roundToInt()
        drawImage(image,IntOffset(col*image.width/3,pose*image.height/2),IntSize(image.width/3,image.height/2),
            IntOffset(x,0),IntSize(side,side),filterQuality=FilterQuality.Low)
    }
}

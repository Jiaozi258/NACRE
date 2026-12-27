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
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

import android.content.SharedPreferences
import kotlin.random.Random

internal data class Crop(val name:String,val seconds:Int,val price:Int,val sale:Int,val level:Int,val icon:String)
internal val crops=listOf(
    Crop("萝卜",45,0,3,1,"🥕"), Crop("南瓜",125,4,13,1,"🎃"), Crop("草莓",240,10,29,1,"🍓"), Crop("月光豆",420,20,55,1,"🫘"),
    Crop("土豆",60,1,6,1,"🥔"), Crop("小麦",90,2,8,1,"🌾"), Crop("白菜",150,3,12,1,"🥬"), Crop("番茄",270,6,22,2,"🍅"),
    Crop("玉米",600,10,40,2,"🌽"), Crop("茄子",780,13,49,2,"🍆"), Crop("辣椒",900,16,59,2,"🌶️"), Crop("西瓜",1200,17,73,3,"🍉"),
    Crop("蓝莓",1300,24,88,3,"🫐"), Crop("葡萄",1800,26,106,3,"🍇"), Crop("向日葵",600,12,44,2,"🌻"), Crop("玫瑰",900,17,69,3,"🌹"),
    Crop("郁金香",1350,21,92,3,"🌷"), Crop("薰衣草",1800,29,128,4,"🪻"), Crop("咖啡豆",3600,40,190,4,"☕"), Crop("茶叶",5400,54,230,4,"🍃"),
    Crop("甘蔗",7200,65,288,5,"🎋"), Crop("星尘莓",14400,100,540,6,"✨"), Crop("幽灵菇",18000,128,680,6,"🍄"), Crop("珍珠花",28800,155,980,6,"🪷")
)
internal val weatherNames=listOf("晴","阴","小雨","雷雨","薄雾","雪")
internal fun weather(now:LocalDateTime):Int {
    val r=Random(now.toLocalDate().toEpochDay()*11+now.hour/4)
    return when(r.nextInt(10)){
        in 0..3->0
        4,5->1
        6,7->2
        8->if(now.monthValue in 5..9)3 else 4
        else->if(now.monthValue in listOf(12,1,2))5 else 4
    }
}
internal fun harvestAt(planted:Long,seconds:Int,watered:Boolean)=planted+seconds*(if(watered)700L else 1000L)
internal fun unitPrice(c:Crop,q:Int)=c.sale*listOf(100,135,180,260)[q]/100
internal fun quality(roll:Int,wet:Boolean,rich:Boolean,sun:Boolean,boost:Boolean):Int {
    val v=roll+(if(wet)9 else 0)+(if(rich)17 else 0)+(if(sun)6 else 0)+(if(boost)25 else 0)
    return when {v>=112->3;v>=92->2;v>=63->1;else->0}
}
private val grades=listOf("普通","银星","金星","珍珠")
private val recipes=listOf(2,13,5,18,19,14,3,23)
private val goods=listOf("草莓果酱","葡萄汁","面包","咖啡","红茶","蜂蜜","月光糖","珍珠香水")
private val requests=listOf(0 to 7,1 to 11,2 to 19,3 to 4,5 to 18,6 to 10,7 to 2,8 to 0)
private val notes=listOf("明天有客人，挑几个熟透的。","想请怡姐吃。她说不馋，我不信。","借阅室要办茶会，劳驾了。","烤一炉带到船上。","我没熬夜。别问。","听说骑士都吃这个。","当然是用来征服世界！","给隔壁刚搬来的小两口送一篮。")

internal class Garden(val p:SharedPreferences){
    fun n(key:String,default:Int=0)=p.getInt(key,default)
    fun flag(key:String)=p.getBoolean(key,false)
    val level get()=n("land",1)
    val side get()=level+2
    val money get()=n("coins",12)
    val minutes get()=p.getLong("leisure",0L)/60000L
    fun available(k:Int)=crops[k].level<=level && (k!=23 || flag("gift8"))
    fun stock(k:Int,q:Int)=n("store$k/$q")
    fun count(k:Int)=(0..3).sumOf{stock(k,it)}
    fun ready(i:Int):Long{
        val c=crops.getOrNull(n("plot$i",-1))?:return 0L
        return harvestAt(p.getLong("planted$i",0),c.seconds,flag("wet$i"))-p.getLong("fast$i",0)
    }
    fun plot(i:Int,seed:Int,now:Long,sky:Int,tool:Int,roll:Int=Random.nextInt(100)):String {
        if(i !in 0 until side*side)return "田界外不能种植。"
        val k=n("plot$i",-1)
        val e=p.edit()
        if(k !in crops.indices){
            if(tool!=0)return "先切到播种，种一株苗。"
            val c=crops[seed]
            if(!available(seed)||money<c.price)return "先种免费萝卜，或换种子。"
            val rain=sky in 2..3
            e.putInt("plot$i",seed).putLong("planted$i",now).putBoolean("wet$i",flag("sprinkler")||rain)
                .putBoolean("sun$i",sky==0||flag("greenhouse")).putInt("coins",money-c.price).apply()
            return "种好了${c.name}。"+if(flag("wet$i"))"土是湿的。" else "再点浇水，省三成时间。"
        }
        val c=crops[k]
        if(now>=ready(i)){
            val q=quality(roll,flag("wet$i"),flag("rich$i"),flag("sun$i"),flag("boost$i"))
            listOf("plot","planted","wet","rich","fast","sun","boost").forEach {e.remove(it+i)}
            e.putInt("store$k/$q",stock(k,q)+1).putInt("harvests",n("harvests")+1)
            if(k==14 && (0 until side*side).all{n("plot$it",-1)==14})e.putBoolean("butterfly",true)
            e.apply()
            p.finishRound(8,1,q+1)
            return "入库 · ${grades[q]}${c.name}，可售 ${unitPrice(c,q)} 金币。"
        }
        when(tool){
            0->{
                if(flag("wet$i"))return "土还湿着。成熟后点一下收获。"
                e.putBoolean("wet$i",true).apply()
                return "浇好了。"
            }
            1->{
                if(flag("rich$i")||money<2)return "已施肥或余额不足。"
                e.putInt("coins",money-2).putBoolean("rich$i",true).apply()
                return "肥料拌好了，优质概率提高。"
            }
            else->{
                val key=if(tool==2)"fast$i" else "boost$i"
                if(minutes<5||p.contains(key))return "需要 5 分钟悠闲时光，每项每株限一次。"
                if(tool==2)e.putLong(key,(ready(i)-now+1)/2) else e.putBoolean(key,true)
                e.putLong("leisure",p.getLong("leisure",0)-300000).apply()
                return if(tool==2)"剩余时间减半。" else "品质概率已提升。"
            }
        }
    }
    fun sell(k:Int,q:Int):String{
        val qty=stock(k,q)
        val cash=qty*unitPrice(crops[k],q)
        p.edit().remove("store$k/$q").putInt("coins",money+cash).apply()
        return "卖出 $qty 份，收到 $cash 金币。"
    }
    private fun take(k:Int,amount:Int):SharedPreferences.Editor? {
        if(count(k)<amount)return null
        var left=amount
        val e=p.edit()
        for(q in 0..3){
            val have=stock(k,q)
            val used=minOf(left,have)
            left-=used
            e.putInt("store$k/$q",have-used)
        }
        return e
    }
    fun order(i:Int,day:Int,skip:Boolean):String{
        val (id,k)=requests[i]
        if(n("order$i")==day)return "今天这单已经处理过了。"
        if(skip){p.edit().putInt("order$i",day).apply();return "已经回信，明天再来。"}
        val e=take(k,3)?:return "仓库要有三份${crops[k].name}。"
        e.putInt("order$i",day).putInt("coins",money+5*crops[k].sale+10)
            .putBoolean("delivery$id",true).apply()
        return "已送到${residents[id].name}手里，下回见面聊聊。"
    }
    fun process(index:Int,now:Long):String{
        val k=recipes[index]
        if(level<5 && !(k==14&&flag("hive")))return "先建加工坊，蜂箱可提前酿蜜。"
        val job=n("job",-1)
        if(job>=0){
            if(now<p.getLong("done",0L))return "还在加工。"
            val price=crops[recipes[job]].sale*6
            p.edit().remove("job").remove("done").putInt("coins",money+price).apply()
            return "卖出${goods[job]}，收到 $price 金币。"
        }
        val e=take(k,2)?:return "需要两份${crops[k].name}，先用普通品质。"
        e.putInt("job",index).putLong("done",now+if(k==14&&flag("hive"))60000 else 180000).apply()
        return "开始制作${goods[index]}。"
    }
    fun buy(key:String,cost:Int):String{
        if(key=="land"&&level>=6 || key!="land"&&flag(key))return "已经建好。"
        if(money<cost)return "金币不够。"
        val e=p.edit().putInt("coins",money-cost)
        if(key=="land"){
            // Maintain existing plot coordinates while increasing the row stride.
            for(i in side*side-1 downTo 0)for(prefix in listOf("plot","planted","wet","rich","sun","fast","boost")){
                val at=i+i/side
                val keyOld=prefix+i
                val to=prefix+at
                when(prefix){
                    "plot"->e.putInt(to,n(keyOld,-1))
                    "planted","fast"->if(p.contains(keyOld))e.putLong(to,p.getLong(keyOld,0)) else e.remove(to)
                    else->if(p.contains(keyOld))e.putBoolean(to,flag(keyOld)) else e.remove(to)
                }
                if(i%side==side-1)e.remove(prefix+(at+1))
            }
            e.putInt("land",level+1)
        }else e.putBoolean(key,true)
        e.apply()
        return "建成了！"
    }
}

@Composable
internal fun TownAction(label:String,on:Boolean=true,click:()->Unit){
    Text(label,color=if(on)Color(0xffffedc4) else Color(0xffc6bcd0),fontSize=14.sp,
        modifier=Modifier.clip(RoundedCornerShape(10.dp)).background(if(on)Color(0xff405359) else Color(0xff373444))
            .clickable(enabled=on,onClick=click).padding(12.dp,10.dp))
}
@Composable
internal fun Choices(labels:List<String>,selected:Int=-1,choose:(Int)->Unit){
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        labels.forEachIndexed { i,label->TownAction((if(selected==i)"● " else "")+label){choose(i)} }
    }
}

@Composable
private fun Produce(sheet:ImageBitmap?,index:Int,modifier:Modifier,scale:Float=1f){
    if(sheet==null)return
    Canvas(modifier){
        val side=sheet.width/6
        val d=(size.minDimension*scale).roundToInt().coerceAtLeast(1)
        drawImage(sheet,IntOffset(index%6*side,index/6*side),IntSize(side,side),
            IntOffset(((size.width-d)/2).roundToInt(),((size.height-d)/2).roundToInt()),IntSize(d,d),filterQuality=FilterQuality.Low)
    }
}

@Composable
private fun BoxScope.Apiary(farm:Garden,clock:State<Float>){
    val bees=farm.flag("hive")
    val butterfly=farm.flag("butterfly")
    val dark=LocalDateTime.now().hour !in 6..18
    Canvas(Modifier.matchParentSize()){
        val t=clock.value
        val w=size.width
        val h=size.height
        if(dark)drawRect(Color(0x55293260))
        repeat(5){i->
            val y=(i*.19f+t*.29f)%1
            drawCircle(Color.White,3+6*y,Offset(w*(.118f+.01f*sin(t+y)),h*(.21f-y*.2f)),alpha=.45f*(1-y))
        }
        for(i in 0..if(bees)6 else 1){
            val x=(.52f+.12f*sin(t+i*2))*w
            val y=(.52f+.14f*sin(t*1.5f+i))*h
            val ink=if(butterfly&&i==0)Color(0xff64e7ff) else Color(0xffffd755)
            val s=if(butterfly&&i==0)8f else 4f
            drawCircle(Color(0xff503727),s+2,Offset(x,y))
            drawCircle(ink,s,Offset(x,y))
            drawLine(ink,Offset(x-s*2,y-s),Offset(x+s*2,y-s*abs(sin(t*17))),s)
        }
        for(i in 0..4){
            val y=h*(.6f+i*.07f)
            drawLine(Color.White,Offset(w*.72f+sin(3*t+i)*7,y),Offset(w*.72f+sin(3*t+i)*7+w*.018f,y),2f,alpha=.55f)
        }
    }
}

@Composable
internal fun FarmScreen(close:()->Unit){
    val prefs=townPrefs()
    val farm=remember(prefs){Garden(prefs)}
    var now by remember {mutableLongStateOf(System.currentTimeMillis())}
    var seed by rememberSaveable { mutableIntStateOf(0) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val scroll=rememberScrollState()
    LaunchedEffect(tab){scroll.scrollTo(0)}
    var tool by rememberSaveable { mutableIntStateOf(0) }
    var refresh by remember {mutableIntStateOf(0)}
    var hint by rememberSaveable { mutableStateOf("点空地播种，再点浇水。成熟后点一下入库，作物不会枯萎。") }
    val life=LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(life){life.repeatOnLifecycle(Lifecycle.State.RESUMED){while(isActive){now=System.currentTimeMillis();delay(1000)}}}
    fun change(message:String){hint=message;refresh++;now=System.currentTimeMillis()}
    val localTime=java.time.Instant.ofEpochMilli(now).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
    val day=localTime.toLocalDate().toEpochDay().toInt()
    val sky=weather(localTime)
    val gold=Color(0xffffdf9c)
    val side=remember(refresh){farm.side}
    val level=farm.level
    val produce=rememberTownArt("produce",2)
    val motion=remember{mutableFloatStateOf(0f)}
    val quiet=LowMotion
    LaunchedEffect(life,quiet,tab){
        if(!quiet&&tab==0)life.repeatOnLifecycle(Lifecycle.State.RESUMED){
            while(isActive){motion.floatValue+=.07f;delay(70)}
        }
    }
    var harvested by remember{mutableIntStateOf(-1)}
    LaunchedEffect(harvested){ if(harvested>=0){delay(660);harvested=-1} }
    Column(Modifier.fillMaxSize().background(Color(0xff183832)).systemBarsPadding().verticalScroll(scroll).padding(12.dp),
        verticalArrangement=Arrangement.spacedBy(9.dp)){
        Row(if (Ios) Modifier.iosGlass(22.dp,inset=true).padding(horizontal=10.dp) else Modifier,verticalAlignment=Alignment.CenterVertically){
            Text("北岸农场   ·   ${weatherNames[sky]}   ${farm.money} 金币",color=gold,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
            TextButton(onClick=close){Text("离开",color=Color.White)}
        }
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))){
            TownFrame("farm", Modifier.fillMaxWidth().aspectRatio(1536f / 340f), sample = 2)
            if(farm.flag("decor"))Text("✦   ⭐   ✦   ⭐   ✦   ⭐   ✦",Modifier.align(Alignment.TopCenter),color=gold)
            if(farm.flag("butterfly"))Text("🦋",Modifier.align(Alignment.CenterEnd))
            if(farm.flag("night"))Box(Modifier.matchParentSize().background(Color(0x68252969)))
            Apiary(farm,motion)
            SkyLayer(sky)
            if(harvested>=0&&!quiet){
                val jump=remember(harvested){androidx.compose.animation.core.Animatable(0f)}
                LaunchedEffect(jump){jump.animateTo(1f,androidx.compose.animation.core.tween(600))}
                Produce(produce,harvested,Modifier.align(Alignment.Center).size(38.dp).graphicsLayer{
                    translationX=size.width*2*jump.value
                    translationY=-size.height*.68f*sin(jump.value*PI.toFloat())
                    alpha=1-jump.value
                })
            }
        }
        Choices(listOf("田地","种子","仓库","订单","加工","建造"),tab){tab=it}
        Text(hint,color=Color.White,fontSize=14.sp,lineHeight=20.sp,modifier=Modifier.heightIn(min=40.dp))
        when(tab){
            0->{
                Choices(listOf("播种 / 浇水","肥料 2币","加速 5分","提质 5分"),tool){tool=it}
                Text("${crops[seed].name}  ·  ${crops[seed].price} 币     悠闲时光 ${farm.minutes} 分",color=gold)
                Column(Modifier.widthIn(max=500.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
                    repeat(side){y->Row(horizontalArrangement=Arrangement.spacedBy(3.dp)){
                        repeat(side){x->
                            val i=y*side+x
                            val k=farm.n("plot$i",-1)
                            val crop=crops.getOrNull(k)
                            val left=farm.ready(i)-now
                            val live=crop!=null&&left>0
                            val symbol=when{
                                crop==null->"＋"
                                left<=0->crop.icon
                                left>crop.seconds*580->"•"
                                left>crop.seconds*260->"🌱"
                                else->"🌿"
                            }
                            Column(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(5.dp))
                                .background(when{crop!=null&&!live->Color(0xff57742c);farm.flag("wet$i")->Color(0xff5b3830);else->Color(0xff91573a)})
                                .clickable{
                                    val result=farm.plot(i,seed,System.currentTimeMillis(),sky,tool)
                                    if(result.startsWith("入库")&&k>=0)harvested=k
                                    change(result)
                                },
                                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                                if(crop!=null && (left<=0||left<crop.seconds*260)){
                                    Produce(produce,k,Modifier.size((if(side>=6)23 else 36).dp).graphicsLayer{
                                        transformOrigin=TransformOrigin(.5f,1f)
                                        rotationZ=if(quiet)0f else 4*sin(motion.floatValue*1.7f+i)
                                    },if(live).62f else 1f)
                                }else Text(symbol,color=gold,fontSize=(if(side>=6)16 else 23).sp,lineHeight=19.sp)
                                if(live)Text(if(left>60000)"${(left+59999)/60000}m" else "${(left+999)/1000}s",
                                    color=Color.White,fontSize=10.sp,lineHeight=11.sp,maxLines=1)
                                if(side<=4 && crop!=null)Text(crop.name,fontSize=11.sp,color=gold,maxLines=1)
                            }
                        }
                    }}
                }
            }
            1->crops.forEachIndexed{i,c->
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                Produce(produce,i,Modifier.size(37.dp))
                TownAction("${c.name}  ${c.seconds}秒  种 ${c.price} / 售 ${c.sale}  "+
                    if(farm.available(i))"选用" else if(i==23)"六级 · Harry 赠礼" else "${c.level}级",farm.available(i)){
                        seed=i;tab=0;tool=0;change("已选${c.name}。")
                    }
                    }
            }
            2->{
                Text("点一行卖掉该品质全部库存。加工和订单也会使用库存。",color=gold)
                crops.forEachIndexed{i,c->for(q in 0..3){
                    val qty=farm.stock(i,q)
                    if(qty>0)TownAction("${c.icon} ${grades[q]}${c.name} × $qty   卖 ${qty*unitPrice(c,q)} 币"){ change(farm.sell(i,q)) }
                }}
            }
            3->{
                Text("每日新委托  ·  可拒绝，交货优先使用普通品质。",color=gold)
                requests.forEachIndexed { i,(id,k)->
                    if(farm.n("order$i")!=day && farm.available(k)){
                        Text(residents[id].name+"  “"+notes[i]+"”",color=Color.White)
                        Choices(listOf("交付${crops[k].name} ${farm.count(k)}/3 · ${5*crops[k].sale+10} 币","婉拒")){
                            change(farm.order(i,day,it==1))
                        }
                    }
                }
            }
            4->{
                val job=farm.n("job",-1)
                if(job>=0)TownAction(goods[job]+" · "+if(now>=prefs.getLong("done",0))"收取并出售" else "剩 ${(prefs.getLong("done",0)-now)/1000+1} 秒"){
                    change(farm.process(job,now))
                }else recipes.forEachIndexed { i,k->
                    TownAction("${crops[k].name} ×2 → ${goods[i]}   ${6*crops[k].sale} 币"){change(farm.process(i,now))}
                }
            }
            5->{
                Text("农场 $level 级 · 升级解锁种子、设施，五级自带加工坊。",color=gold)
                if(level<6)TownAction("扩建至 ${side+1} × ${side+1}   ${level*level*40} 币"){change(farm.buy("land",level*level*40))}
                listOf("sprinkler" to "洒水器 · 自动浇新苗","hive" to "蜂箱 · 提早酿蜜","orchard" to "果树 · 每天一篮果子","greenhouse" to "温室 · 全天日照").forEachIndexed{i,(key,label)->
                    val need=listOf(3,4,4,6)[i]
                    val cost=(i+1)*90
                    TownAction(label+if(farm.flag(key))" ✓" else "  $need 级 $cost 币",level>=need&&!farm.flag(key)){change(farm.buy(key,cost))}
                }
                if(farm.flag("orchard")&&farm.n("fruitDay")!=day)TownAction("收获果树"){
                    if(farm.n("fruitDay")!=day)prefs.edit().putInt("fruitDay",day).putInt("store13/1",farm.stock(13,1)+3).apply()
                    change("收获三份银星葡萄。")
                }
                Text("音乐和 ASMR 实际播放一分钟，积累一分钟悠闲时光。",color=gold)
                listOf("decor" to "星星挂灯","night" to "暮色背景").forEach{(key,label)->
                    val owned=farm.flag("own$key")
                    TownAction(label+if(owned)" · 切换" else " · 10 分钟",owned||farm.minutes>=10){
                        val e=prefs.edit()
                        if(!farm.flag("own$key"))e.putLong("leisure",prefs.getLong("leisure",0)-600000)
                        e.putBoolean("own$key",true).putBoolean(key,!farm.flag(key)).apply()
                        change("农场布置已更新。")
                    }
                }
            }
        }
        Sideline(8,when{hint.startsWith("入库")->2;hint.startsWith("种好")->1;hint.startsWith("建成")->3;else->0},
            "先别急着拔，我头一回种地也这样。","留点给怡，今天她正好开火。","嚯，这地比我当年的还阔！")
    }
}

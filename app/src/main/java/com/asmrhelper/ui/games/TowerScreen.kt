package com.asmrhelper.ui.games

import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.asmrhelper.ui.components.FrostedAlertDialog
import org.json.JSONObject
import kotlin.math.*

internal fun enemyPath(area: Int, boss: Boolean): String =
    "tower/${area + if (boss) 5 else 0}"

internal val ashGold=Color(0xffffd695)
internal val ashInk=Color(0xfff1e3ff)
internal val ashMint=Color(0xffa8e1d2)
internal val ashRed=Color(0xffffae99)
internal typealias TowerUpdate = (Tower.()->Unit)->Unit

private fun SharedPreferences.saveClimb(run:Tower, before:String){
    val edit=edit().putString("ashRun",run.data.toString())
    val peak=if(run.fifty)"peak50" else "peak"
    if(run.floor>getInt(peak,0))edit.putInt(peak,run.floor)
    if(before!=run.phase && run.phase=="lost"){
        if(run.n("endless")==0)finishRound(6,-1,run.floor)
        edit.putInt("deaths",getInt("deaths",0)+1)
    }
    if(before!=run.phase && run.phase=="victory"){
        finishRound(6,1,if(run.fifty)50 else 30)
        edit.putBoolean("cleared",true)
        if(run.fifty)edit.putInt("clearRank",max(getInt("clearRank",-1),run.rank))
    }
    if(run.phase=="retired")edit.putBoolean("home",true)
    if(run.n("endless")==1)edit.putBoolean("stars",true)
    // Discoveries only change on entering/leaving a room, not on every hit.
    if(before!="fight" || run.phase!="fight" || run.n("turn")==1 && run.n("hits")==0){
        run.data.keys().forEach { key->
            if(key.startsWith("found")||key.startsWith("met")||key.startsWith("saw")||
                key.startsWith("seen")||key=="letter"||key=="echo"&&run.n(key)>0)
                edit.putBoolean("ash$key",true)
        }
    }
    edit.apply()
}

@Composable
internal fun TowerScreen(close:()->Unit){
    val prefs=townPrefs()
    var state by remember {
        val data=runCatching{JSONObject(prefs.getString("ashRun","{}")!!)}.getOrElse{JSONObject()}
        mutableStateOf(Tower(data).also{it.legacy(prefs.getString("tower",null))})
    }
    val run=state
    var home by remember{mutableStateOf(true)}
    var panel by remember{mutableIntStateOf(0)}
    var confirmLoss by remember{mutableStateOf(false)}
    val update:TowerUpdate={ action->
        if(state===run){
            val before=run.phase
            run.action()
            prefs.saveClimb(run,before)
            state=Tower(run.data,run.rng)
            panel=0
            if(run.phase=="lost"||run.phase=="retired")home=true
        }
    }
    val bg=Brush.verticalGradient(listOf(Color(0xff201a31),Color(0xff151520)))
    CompositionLocalProvider(LocalContentColor provides ashInk) {
        Column(Modifier.fillMaxSize().background(bg).systemBarsPadding().padding(horizontal=14.dp,vertical=6.dp),
            verticalArrangement=Arrangement.spacedBy(8.dp)){
            Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically){
                Text(if(home)"灰烬之塔" else regions[run.zone]+"  ·  "+run.floor+" 层",
                    color=ashGold,fontSize=19.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
                if(!home && run.phase=="fight" && panel==0)TextButton(onClick={confirmLoss=true}){
                    Text("结束本次战斗",color=ashInk.copy(.8f),fontSize=12.sp)
                }
                TextButton(onClick=close){Text(if(home)"离开" else "保存离开",color=ashGold)}
            }
            if(home){
                TowerHome(prefs,run,close,{if(run.modern)run.say(3);home=false}){job,rank,pact->
                    val fresh=Tower()
                    fresh.startForge(job,rank,pact)
                    if(run.floor>0)fresh.say(if(run.phase=="lost")4 else 2)
                    prefs.saveClimb(fresh,"start")
                    state=fresh;home=false;panel=0
                }
                return@Column
            }
            BackHandler{if(panel!=0)panel=0 else home=true}
            if(confirmLoss)FrostedAlertDialog(
                onDismissRequest={confirmLoss=false},title={Text("结束本次战斗？")},
                text={Text("本场按失败结算，本次冒险结束。想稍后继续，请选「保存离开」。")},
                dismissButton={TextButton(onClick={confirmLoss=false}){Text("继续战斗")}},
                confirmButton={TextButton(onClick={confirmLoss=false;update{concede()}}){Text("认负并结束")}}
            )
            Row(verticalAlignment=Alignment.CenterVertically){
                Text((if(run.fifty)"进阶 ${run.rank}" else "旧塔")+" · "+jobs[run.job],
                    color=ashMint,fontSize=13.sp,modifier=Modifier.weight(1f))
                TextButton(onClick={panel=if(panel==1)0 else 1}){Text(if(panel==1)"收起" else "背包",color=ashInk)}
                TextButton(onClick={panel=if(panel==2)0 else 2}){Text(if(panel==2)"收起" else "地图",color=ashInk)}
            }
            val scroll=rememberScrollState()
            val config=androidx.compose.ui.platform.LocalConfiguration.current
            if(panel==0 && run.phase=="fight" && config.screenHeightDp<480 && config.screenWidthDp>=560){
                Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Column(Modifier.weight(1f).verticalScroll(scroll),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        EnemyCard(run)
                    }
                    Box(Modifier.weight(1f)){PlayerActions(run,update)}
                }
                return@Column
            }
            LaunchedEffect(run.floor,run.phase,panel,run.n("secondBoss")){scroll.scrollTo(0)}
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll),verticalArrangement=Arrangement.spacedBy(10.dp)){
                when {
                    panel==1->Backpack(run,update)
                    panel==2 || run.phase=="route" -> {
                        Text("${run.hp}/${run.n("max")} 生命   ·   ${run.n("gold")} 金   ·   药 ×${run.n("pot")+run.n("large")}",color=ashMint)
                        if(run.message.isNotEmpty())Text(run.message,color=ashInk,fontSize=14.sp)
                        if(run.fifty)RegionMap(run,update)
                        else {
                            Text("旧塔 · 每六层一位守门人",color=ashGold)
                            if(run.phase=="route")run.routes().forEach{r->TownAction(if(r==2)bosses[run.zone] else rooms[r]){update{choose(r)}}}
                        }
                    }
                    run.phase=="fight"->EnemyCard(run)
                    else->TowerRoom(run,prefs.getBoolean("gift6",false),update)
                }
                if(panel==0&&run.modern)ForgeSpeech(run)
                if(panel==0 && !run.modern && run.phase!="fight")Sideline(6,when{run.phase=="victory"->3;run.hp<16->2;else->0},
                    "听脚步。它要换招了。","~别逞强，把药用掉。","我把炉火留着呢。回来吧。")
            }
            if(panel==0 && run.phase=="fight")PlayerActions(run,update)
        }
    }
}

@Composable
private fun TowerHome(p:SharedPreferences,run:Tower,close:()->Unit,resume:()->Unit,start:(Int,Int,Int)->Unit){
    var section by remember{mutableIntStateOf(0)}
    var hero by remember{mutableIntStateOf(0)}
    var rank by remember{mutableIntStateOf(p.getInt("lastRank",0).coerceIn(0,5))}
    var pact by remember{mutableIntStateOf(1)}
    var confirm by remember{mutableStateOf(false)}
    val active=run.phase !in listOf("start","retired","lost")
    fun launchGame(){ p.edit().putInt("lastRank",rank).apply();start(hero,rank,pact) }
    BackHandler{if(section!=0)section=0 else close()}
    if(confirm)FrostedAlertDialog(onDismissRequest={confirm=false},title={Text("开始新冒险？")},
        text={Text("将替换第 ${run.floor} 层的存档，保留回忆和已解锁的职业。")},
        confirmButton={TextButton(onClick={confirm=false;launchGame()}){Text("开始新局")}},
        dismissButton={TextButton(onClick={confirm=false}){Text("保留存档")}})
    key(section){
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
            if(section!=0)TextButton(onClick={section=0}){Text("‹  返回开始页",color=ashGold)}
            when(section){
                0->{
                    Text(if(run.phase=="lost")run.message else "东北矿洞的阶梯一直往上。越过五道门，能看见镇上的灯。",color=ashInk)
                    Text("五个地区  ·  五十层",color=ashGold)
                    if(active)TownAction("继续 · ${jobs[run.job]}  /  第 ${run.floor} 层  /  "+if(run.fifty)"进阶 ${run.rank}" else "旧塔",true,resume)
                    TownAction("新冒险"){section=1}
                    TownAction("回忆"){section=2}
                    if(run.modern&&run.phase=="lost")AsheLine(39) else Sideline(6,if(run.phase=="lost")1 else -1,"~先喝口水。刚才那招我也未必挡得住。")
                }
                1->{
                    Text("选择职业",color=ashGold)
                    val peak=max(p.getInt("peak",0),p.getInt("peak50",0))
                    jobs.forEachIndexed{i,name->
                        val need=when{
                            i==2&&peak<6->"登上第六层"
                            i==3&&peak<13->"登上第十三层"
                            i==4&&!p.getBoolean("gift6",false)->"Ashe 赠礼"
                            else->null
                        }
                        TownAction((if(hero==i)"◆ " else "")+name+"  ·  "+(need?:"${forgeHP[i]} HP"),need==null){hero=i}
                    }
                    Text("进阶 $rank"+if(rank==0)" · 新手" else " · 累计生效",color=ashGold)
                    Choices((0..5).map{it.toString()},rank){rank=it}
                    Text(ranks.subList(if(rank==0)0 else 1,rank+1).joinToString(" · "),fontSize=13.sp)
                    if(rank>=3){
                        Text("恶魔诅咒 · 选一项",color=ashRed)
                        curses.forEachIndexed{i,label->TownAction((if(pact==i+1)"◆ " else "")+label){pact=i+1}}
                    }
                    TownAction("进入矿井  ›"){if(active)confirm=true else launchGame()}
                }
                else->Memories(p,run)
            }
        }
    }
}

@Composable
private fun Memories(p:SharedPreferences,run:Tower){
    var tab by remember{mutableIntStateOf(0)}
    Choices(listOf("遗物","怪物","见闻","战绩"),tab){tab=it}
    when(tab){
        0->{
            for(j in 0..5){
                val found=(if(j==5)25..36 else 1..24).filter{p.getBoolean("ashfoundNew${j}_$it",false)}
                if(found.isNotEmpty())Text(jobs.getOrNull(j)?:"共享",color=ashGold)
                for(id in found)RelicDetails(heirloom(j,id))
            }
            if(relics.indices.any{p.getBoolean("ashfound$it",false)})Text("旧塔藏品",color=ashGold)
            relics.indices.forEach{i->if(p.getBoolean("ashfound$i",false)||run.has(i))
            Text(relics[i][0]+" · "+climbEffects[i])}
        }
        1->for(z in 0..4){
            Text(regions[z],color=ashGold)
            for(i in z*4..z*4+3)if(p.getBoolean("ashseen$i",false))Text(creatures[i]+" · "+beastNotes[i])
            if(p.getBoolean("ashmet$z/1",false)||p.getBoolean("ashmet$z/0",false))Text(foes[z]+" · "+beastNotes[20+z])
            if(p.getBoolean("ashmet$z/2",false))Text(bosses[z]+" · "+bossHints[z])
        }
        2->{
            if(p.getBoolean("ashletter",false))Text("旧信 · 我曾发誓要守住城门，可我先赶回了家。那里有人等我。——Ashe",color=ashGold)
            if(p.getBoolean("ashecho",false))Text("墙中的暗号 · 三长两短。",color=ashGold)
            stories.forEachIndexed{i,row->if(p.getBoolean("ashsaw$i",false))Text(row.take(2).joinToString(" · "))}
        }
        else->{
            Text("新塔最高 ${p.getInt("peak50",0)} 层   ·   旧塔 ${p.getInt("peak",0)} 层")
            Text("倒下 ${p.getInt("deaths",0)} 次")
            if(p.getInt("clearRank",-1)>=0)Text("最高通关 · 进阶 ${p.getInt("clearRank",0)}",color=ashGold)
            if(p.getBoolean("home",false))Text("回家的路 · 你把星图铺在了餐厅的桌子上。")
            if(p.getBoolean("stars",false))Text("追星者 · 阶梯一直通向下一颗星。")
        }
    }
    Text("探索中收集的条目会永久保留。",color=ashGold,fontSize=13.sp)
}

@Composable
private fun Backpack(run:Tower,update:TowerUpdate){
    if(run.modern)return ForgeBag(run,update)
    with(run){
        Text("生命 $hp/${n("max")}   攻 ${n("power")}   防 ${n("def")}   金 ${n("gold")}   药 ×${n("pot")}",color=ashMint)
        if(n("pact")>0)Text(curses[n("pact")-1],color=ashRed)
        for((key,label) in mapOf("curse" to "普通诅咒","ally" to "同伴 · 剩余战数","ward" to "护符 · 剩余战数",
            "cold" to "淬火 · 剩余战数","speed" to "下战额外行动","loan" to "借来的明天","credit" to "本战借时",
            "forfeit" to "放弃下笔战利金","rune" to "开场魔力","echo" to "暗号","leech" to "汲取")){
            if(n(key)>0&& (key!="credit" || phase=="fight"&&n("turn")<=2))Text("$label  ×${n(key)}")
        }
        if(fifty) {
            Text("强化 ${n("forge")}/3  ·  "+if(n("smith")>0)"本区已强化" else "本区尚可强化一次",color=ashGold)
            if(n("coupon")>0 && n("smith")==0 && n("forge")<3 && phase=="route")
                TownAction("使用锻造券 · 强化攻击"){update{enhance(true);put("coupon",0)}}
        }
        if(fifty && job==1)Text("血刃消耗 2 血。连续使用时伤害降低，不再获得 4 甲。",fontSize=13.sp)
        if(fifty && job==0)Text("同轮攻击并完全挡住敌人，反击 2 点。",fontSize=13.sp)
        Text("本局遗物",color=ashGold)
        if(relics.indices.none(::has))Text("背包里还没有遗物。")
        for(i in relics.indices)if(has(i)){
            Text(relicLabel(i)+if(i==3&&n("revived")==1)"（已用）" else "")
            if(job==4&&phase=="route"&&(!fifty || n("smith")==0 && n("forge")<3))
                TownAction("熔炼 · 攻击 +"+if(fifty)"1" else "2"){
                    update{if(fifty)smelting(i) else if(has(i)){drop(i);add("power",2)}}
                }
        }
        if(fifty)Text("直伤加成合计上限 90%。汲取每轮至多一次，战斗内恢复有上限。",fontSize=12.sp,color=ashInk.copy(.7f))
    }
}

@Composable
private fun TowerRoom(run:Tower,personal:Boolean,update:TowerUpdate){
    if(run.modern)return ForgeRoom(run,personal,update)
    Text("生命 ${run.hp}/${run.n("max")}   ·   ${run.n("gold")} 金   ·   药 ×${run.n("pot")}",color=ashMint)
    Text(run.message,color=ashGold)
    when(run.phase){
        "loot"->{
            repeat(if(run.fifty)run.offers else 3){i->
                val id=run.n("pick$i")
                if(id in relics.indices){
                    val cost=if(run.fifty)run.tradeCost else 0
                    TownAction(run.relicLabel(id)+if(cost>0)" · $cost 金" else "",run.n("gold")>=cost){update{choose(i)}}
                }
            }
            TownAction(if(run.fifty)"放弃遗物 · 6 金" else "放弃遗物 · 攻击 +2"){update{choose(3)}}
        }
        "supply"->{
            Text("守门人的行囊 · 只取一件")
            listOf("休整 · 回复 16","一瓶药剂","18 金").forEachIndexed{i,label->TownAction(label){update{choose(i)}}}
        }
        "room"->{
            if(run.room==3)Text(stories[run.n("story")].take(2).joinToString(" · "))
            val options=if(run.fifty)run.roomLabels(personal) else when(run.room){
                    3->listOf(run.decision(0,personal),run.decision(1,personal))
                    4->listOf("药剂两瓶 · ${run.price} 金","选遗物 · ${run.price} 金")
                    5->listOf("休息","加固护甲")
                    6->listOf("遗物","34 金")
                    7->listOf("上限 +12","净化诅咒")
                    8->listOf("磨刀 · 12 金","锻甲 · 12 金")
                    9->listOf("寻宝","汲取 +1")
                    10->listOf("诅咒换攻击","诅咒换遗物")
                    else->listOf("押10赢30","押10赢遗物")
                }

            val labels=if(run.fifty)options else options+"离开"
            labels.forEachIndexed{i,label->TownAction(label){update{choose(i,personal)}}}
        }
        "victory"->Choices(listOf("继续 · 无尽模式","带星图回家")){i->update{choose(i)}}
    }
}

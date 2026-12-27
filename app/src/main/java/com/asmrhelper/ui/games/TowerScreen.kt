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

import org.json.JSONObject

internal fun enemyPath(area: Int, boss: Boolean): String =
    "tower/${area + if (boss) 5 else 0}"

@Composable
internal fun TowerScreen(close:()->Unit){
    val p=townPrefs()
    var run by remember{
        val data=runCatching{JSONObject(p.getString("ashRun","{}")!!)}.getOrElse{JSONObject()}
        mutableStateOf(Tower(data).also{it.legacy(p.getString("tower",null))})
    }
    var book by remember{mutableIntStateOf(-1)}
    var tick by remember{mutableIntStateOf(0)}
    val scroll=rememberScrollState()
    val phase=remember(tick){run.phase}
    val f=remember(tick){run.floor}
    val gold=Color(0xffffd695)
    val ink=Color(0xfff1e3ff)
    val area=run.zone
    val names=listOf("遗物","怪物","见闻","战绩")
    val personal=p.getBoolean("gift6",false)
    fun update(step:Tower.()->Unit){
        val before=run.phase
        run.step()
        val e=p.edit().putString("ashRun",run.data.toString())
        if(run.floor>0)e.putInt("peak",max(p.getInt("peak",0),run.floor))
        if(before!="lost"&&run.phase=="lost"){
            if(run.n("endless")==0)p.finishRound(6,-1,run.floor)
            e.putInt("deaths",p.getInt("deaths",0)+1)
        }
        if(before!="victory" && run.phase=="victory"){
            p.finishRound(6,1,30)
            e.putBoolean("cleared",true)
        }
        if(run.phase=="retired")e.putBoolean("home",true)
        if(run.n("endless")==1)e.putBoolean("stars",true)
        run.data.keys().forEach { k->if(k.startsWith("found")||k.startsWith("met")||k.startsWith("saw")||k=="letter"||k=="echo")e.putBoolean("ash$k",true) }
        e.apply()
        tick++
    }
    LaunchedEffect(book,phase,f){scroll.scrollTo(0)}
    Column(Modifier.fillMaxSize().background(Color(0xff201a31)).systemBarsPadding().verticalScroll(scroll).padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Row(if (Ios) Modifier.iosGlass(22.dp,inset=true).padding(horizontal=10.dp) else Modifier,verticalAlignment=Alignment.CenterVertically){
            Text(if(f==0)"灰烬之塔" else "${regions[area]} · 第 $f 层",color=gold,fontSize=19.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
            TextButton(onClick={update{};close()}){Text("保存离开",color=gold)}
        }
        @Suppress("UNUSED_VARIABLE") val revision=tick
        Choices(names,book){book=if(book==it)-1 else it}
        if(book>=0){
            BackHandler{book=-1}
            TownAction("‹ 回到冒险"){book=-1}
            when(book){
                0->relics.forEachIndexed{i,row->if(p.getBoolean("ashfound$i",false)||run.has(i)){
                    Text((if(run.has(i))"◆ " else "◇ ")+row.joinToString(" · "),color=ink)
                    if(run.has(i)&&run.job==4&&phase=="route")TownAction("熔炼 ${row[0]} · 攻击 +2"){
                        update {if(has(i)){drop(i);add("power",2)}}
                    }
                }}
                1->for(z in 0..4) for(i in 0..2)if(p.getBoolean("ashmet$z/$i",false))
                    Text(regions[z]+"  ·  "+(if(i==2)bosses[z] else rooms[i]+foes[z]),color=ink)
                2->{
                    if(p.getBoolean("ashletter",false))Text("旧信 · 我曾发誓要守住城门，可我先赶回了家。那里有人等我。——Ashe",color=gold)
                    if(p.getBoolean("ashecho",false))Text("墙中的暗号 · 三长两短。",color=gold)
                    tales.forEachIndexed{i,row->if(p.getBoolean("ashsaw$i",false))Text(row.take(2).joinToString(" · "),color=ink)}
                }
                else->{
                    Text("最高 ${p.getInt("peak",0)} 层    倒下 ${p.getInt("deaths",0)} 次",color=gold)
                    Text(if(p.getBoolean("home",false))"结局 · 回家的路。你把星图铺在了餐厅的桌子上。" else "未归港",color=ink)
                    if(p.getBoolean("stars",false))Text("结局 · 追星者。阶梯一直通向下一颗星。",color=ink)
                    if(p.getInt("deaths",0)>0)Text("第二页 · Ashe 每捡回一个人，就在剑柄上刻一条细痕。已经数不清了。",color=ink)
                }
            }
            Text("探索中收集的条目会永久保留。",color=gold)
            return@Column
        }
        if(phase in listOf("start","retired","lost")){
            Text(if(phase=="lost")run.message else "东北矿洞里有一座向上生长的塔。Jason 在旧书中找到了一个被刮掉的地名。",color=ink)
            Text("每六层一位守门人。第三十层可以归港，也可继续挑战。",color=gold)
            jobs.forEachIndexed{i,label->
                val need=when(i){
                    2->if(p.getInt("peak",0)<6)"登上第六层" else ""
                    3->if(p.getInt("peak",0)<13)"登上第十三层" else ""
                    4->if(!personal)"Ashe 赠礼" else ""
                    else->""
                }
                TownAction(label+" · "+jobInfo[i]+if(need.isEmpty())"" else "（$need）",need.isEmpty()){
                    run=Tower();update{ start(i) }
                }
            }
            Sideline(6,if(phase=="lost")1 else -1,"~先喝口水。刚才那招我也未必挡得住。")
            return@Column
        }
        // Invalidate reads of the compact persisted state after each turn.
        val stats=remember(tick){listOf("max","power","def","armor","gold","pot","ap","curse").map{run.n(it)}}
        Text("${jobs[run.job]}  ${run.hp}/${stats[0]} HP   攻 ${stats[1]}   防 ${stats[2]}   甲 ${stats[3]}   金 ${stats[4]}",color=ink)
        LinearProgressIndicator(progress={run.hp.toFloat()/stats[0].coerceAtLeast(1)},color=gold,modifier=Modifier.fillMaxWidth())
        if(run.n("ally")+run.n("ward")>0)Text("同行 ${run.n("ally")} 战   护符 ${run.n("ward")} 战",color=gold)
        if(stats[7]>0)Text("每轮诅咒 ${stats[7]} 点",color=gold)
        Text(run.message,color=gold)
        when(phase){
            "fight"->{
                val boss=run.boss
                Row(verticalAlignment=Alignment.CenterVertically){
                    TownFrame(
                        path = enemyPath(area, boss),
                        modifier = Modifier.size(102.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xff1f073f))
                            .padding(4.dp),
                        description = if (boss) bosses[area] else foes[area]
                    )
                    Column(Modifier.padding(start=10.dp)){
                        Text((if(boss)bosses[area] else (if(run.room==1)"精英 · " else "")+foes[area])+"  ${run.enemy} HP",color=gold)
                        Text("${run.move} · 预计 ${run.danger} 伤",color=ink)
                        if(run.angry)Text("二阶段 · "+listOf("碎甲","再生","沉默","灼伤","噬魔")[area],color=gold)
                        Text("毒 ${run.n("poison")}   火 ${run.n("fire")}   冰 ${run.n("ice")}",color=ink,fontSize=12.sp)
                    }
                }
                Text("行动  "+"◆".repeat(stats[6])+"    魔力 ${run.n("magic")}   回合 ${run.n("turn")}",color=gold)
                Choices(listOf("攻击 1","格挡 1","技能 2","药 ×${stats[5]}")){i->update{act(i)}}
                TownAction("结束回合    ›"){update{act(4)}}
                Text(if(run.has(10))"沉默之书封印技能。" else jobInfo[run.job]+"。每轮重置护甲，连挡递减。",color=ink,fontSize=13.sp)
            }
            "route"->{
                Text("石阶分岔了。选一条上行路线。",color=ink)
                run.routes().forEach{i->TownAction(if(i==2)bosses[area] else rooms[i]){ update{choose(i)} }}
            }
            "loot"->{
                repeat(3){i->val item=relics.getOrNull(run.n("pick$i"))
                    if(item!=null)TownAction(item.joinToString(" · ")){update{choose(i)}}
                }
                TownAction("放弃遗物 · 攻击 +2"){update{choose(3)}}
            }
            "room"->{
                val story=tales[run.n("story")]
                if(run.room==3)Text(story[0]+" · "+story[1],color=ink)
                val options=when(run.room){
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
                (options+"离开").forEachIndexed{i,str->TownAction(str){update{choose(i,personal)}}}
            }
            "victory"->Choices(listOf("继续 · 无尽模式","带星图回家")){i->update{choose(i)}}
        }
        Sideline(6,when{phase=="victory"->3;run.hp<16->2;phase=="fight"&&run.boss->1;else->0},
            "听脚步。它要换招了。","~别逞强，把药用掉。","我把炉火留着呢。回来吧。")
    }
}

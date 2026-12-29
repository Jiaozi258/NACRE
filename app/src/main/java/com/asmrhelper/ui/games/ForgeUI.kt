package com.asmrhelper.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import com.asmrhelper.ui.components.FrostedAlertDialog
import kotlinx.coroutines.delay

@Composable
internal fun ForgeSpeech(run:Tower){
    var current by remember{mutableIntStateOf(0)}
    var last by remember{mutableLongStateOf(-50000L)}
    val seen=remember{mutableSetOf<Int>()}
    val line=run.n("line")
    LaunchedEffect(run.n("speech")){
        val now=android.os.SystemClock.elapsedRealtime()
        if(line in 1..ashLines.size&&line !in seen&&(now-last>35000||line>=36)){
            last=now;seen.add(line);current=line
        }
    }
    LaunchedEffect(current){if(current>0){delay(4400);current=0}}
    if(current>0)AsheLine(current)
}
@Composable
internal fun AsheLine(line:Int){
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        TownPortrait(6,listOf("normal","happy","sad")[ashFaces[line-1]],Modifier.size(52.dp))
        Text(ashLines[line-1],color=ashInk,fontSize=13.sp,lineHeight=18.sp)
    }
}
@Composable
internal fun FlashLine(run:Tower,player:Boolean){
    val key=if(player)"lastPlayer" else "lastEnemy"
    val text=run.data.optString(key)
    val alpha=remember{Animatable(0f)}
    LaunchedEffect(run.n(key+"Seq"),run.n("battle")){
        alpha.snapTo(0f)
        if(text.isNotEmpty()){
            alpha.animateTo(1f,tween(120));delay(1250);alpha.animateTo(0f,tween(280))
        }
    }
    Text(text,modifier=Modifier.graphicsLayer{this.alpha=alpha.value},color=if(player)ashMint else ashRed,
        fontSize=13.sp,lineHeight=18.sp,maxLines=2)
}
internal val Tower.foeNote get()=when{
    boss&&foeZone==4->"半血后学习最常用动作，接下来两轮抵抗 25%。"
    boss&&foeZone==0->"破阵 · 连续两轮只格挡，下一击穿透一半格挡。"
    boss&&foeZone==1->"看破 · 连续普攻的第四击减伤 30%。"
    boss&&foeZone==3->"截击 · 连续两轮使用攻击技能时，先获得 6 格挡。"
    boss->bossHints[foeZone]
    room==1->beastNotes[20+zone]
    else->beastNotes[kind]
}
internal val Tower.intentLine get()=when{
    n("enemyStun")>0->"眩晕 · 本轮不动"
    n("freeze")>0->"冻结 · 本轮不动"
    else->data.optString("plan")+" · 预计受伤 "+forgeThreat
}
private fun Tower.signs(player:Boolean)=buildList{
    fun status(key:String,name:String){if(n(key)>0)add(name+n(key))}
    if(player){
        status("plating","盔甲");status("playerPoison","毒");status("playerFire","火")
        status("frail","虚弱");status("vulnerable","易伤");status("silence","沉默")
        status("sharp","锋芒");status("doubleHit","倍攻");status("extraMark","后备倍攻");status("doubleBlock","倍挡")
        status("boost","障眼");status("thorns","荆棘");status("hex0","烫印")
        if(shell)add("无实体")
        if(n("freeBasic")>0)add("免费普攻")
        status("tempAp","临时能量");status("root","缠绕");status("brittle","脆弱")
        status("entangle","缠足");status("battleStr","临时力量")
        if(n("twin")>0)add("连击 ×2")
        if(route(3,3)&&up)status("guardTotal","累计格挡")
        if(n("limited")>0)add("眩晕 · 限一次行动")
        if(n("nextLimit")>0)add("下轮眩晕")
        if(form!=0)add(if(form==1)"戈 ×2" else "止")
        if(stunned)add("迟滞 · 先手袭击")
    }else{
        status("fire","火");status("poison","毒");status("freeze","冻结")
        status("cold","寒抗");status("open","易伤");status("weak","虚弱")
        status("ice","冰");status("enemyPlate","盔甲");status("enemyStr","力量");status("barrage","连击")
    }
}.joinToString("  ")

@Composable
internal fun ForgeIntent(run:Tower){
    with(run){
        val effects=signs(false)
        if(effects.isNotEmpty())Text(effects,color=ashGold,fontSize=13.sp)
        val note=when {
            readBasic->"看破 · 下次普攻伤害 −30%"
            breach->"破阵 · 穿透一半格挡"
            intercept->"截击 · 使用攻击技能时敌方先得 6 格挡"
            n("learnTurns")>0->"学习 · "+listOf("","普攻","手动格挡","技能伤害")[n("learned")]+" −25% · 剩 "+n("learnTurns")+" 轮"
            else->null
        }
        if(note!=null)Text(note,color=ashRed,fontSize=13.sp)
        FlashLine(run,false)
    }
}

@Composable
internal fun ForgeControls(run:Tower,update:TowerUpdate){
    with(run){
        Column(Modifier.fillMaxWidth().heightIn(max=300.dp).verticalScroll(rememberScrollState())
            .clip(RoundedCornerShape(16.dp)).background(ashMint.copy(.08f)).padding(12.dp),
            verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text("$hp / ${n("max")} 生命     格挡 ${n("armor")}     能量 ${n("ap")}",color=ashMint)
            Meter(hp,n("max"),ashMint)
            val line=signs(true)
            if(line.isNotEmpty()){
                var info by remember{mutableStateOf(false)}
                if(info)FrostedAlertDialog(onDismissRequest={info=false},title={Text(line)},
                    text={Text("盔甲每轮变为等量格挡，每次未闪避的攻击消耗一层。易伤使受伤增加 25%，虚弱使伤害减少 25%。脆弱使格挡减少 25%。烫印在回合末扣血。")},
                    confirmButton={TextButton(onClick={info=false}){Text("返回")}})
                Text(line,color=ashGold,fontSize=13.sp,modifier=Modifier.clickable{info=true})
            }
            FlashLine(run,true)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                for(a in 0..2){
                    if(a==2&&skillPrice<0)continue
                    val enabled=allowed(a)
                    val label=when(a){
                        0->"普攻 · "+basicCost(0)
                        1->if(basicCost(1)==0)"格挡 · 免费" else "格挡 +"+manualPreview
                        else->"$actionName · $skillPrice"
                    }
                    Box(Modifier.weight(1f).heightIn(min=48.dp).clip(RoundedCornerShape(12.dp))
                        .background(if(enabled)Color(0xff405359) else Color(0xff373444))
                        .clickable(enabled=enabled){update{act(a)}},contentAlignment=Alignment.Center){
                        Text(label,fontSize=14.sp,color=if(enabled)ashGold else ashInk.copy(.46f))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                for(i in listOf(3,5)){
                    val count=n(if(i==3)"pot" else "large")
                    if(count>0)TextButton(enabled=allowed(i),onClick={update{act(i)}}){
                        Text((if(i==3)"小" else "大")+"药 +"+potion(i==5),color=ashInk.copy(if(allowed(i))1f else .45f))
                    }
                }
                Spacer(Modifier.weight(1f))
                TownAction("结束回合"){update{act(4)}}
            }
        }
    }
}

@Composable
internal fun RelicDetails(v:Heirloom){
    Text(listOf("普通","罕见","稀有")[v.rarity]+"  ·  "+v.title+"  /  "+v.path,
        color=when(v.rarity){0->Color.White;1->Color(0xff90caff);else->ashGold},fontSize=15.sp)
    Text(v.effect,color=ashInk.copy(.82f),fontSize=13.sp,lineHeight=19.sp)
}
@Composable
internal fun ForgeBag(run:Tower,update:TowerUpdate){
    with(run){
        Text("生命 $hp/${n("max")}    普攻 ${weapon+n("strength")+if(phase=="fight")n("battleStr") else 0}    格挡 6    ${n("gold")} 金",color=ashMint)
        if(awake==0||awake==4||job==1&&awake!=2||job==2||job==3&&awake!=2)Text(forgeSkills[job])
        if(route(4,1))Text("每次淬刃先获得 4 格挡。")
        if(phase=="fight"&&job==1)Text("虚弱最多 3 轮，易伤最多 4 轮。")
        if(awake>0){
            val b=blessing(job,awake)
            Text(b.title+" · "+b.effect,color=ashGold)
            if(up)Text("强化 · "+if(awake==4)b.upgrade.split("。")[job] else b.upgrade,color=ashMint)
            if(awake==4)Text("敌方攻击减伤 5%")
        }
        if(phase=="fight"){
            val next=when(job){
                0->when(awake){1->"弃盾 · 本场只用普攻与格挡";2->"焚城 · 火 × 普攻次数";3->"夺垒 · 基础伤害 $drainDamage";else->"守式 · 格挡 $parryBlock"}
                1->"刻痕 · ${cutDamage(n("activatedSkill")==0)} 伤害，${cutBlock(n("activatedSkill")==0)} 基础格挡"
                2->if(n("boost")>0)"下一枚翻倍标记 ×4" else if(n("trick")==1)"本场障眼法已用" else ""
                3->if(awake!=2)"炮击 · 伤害 $cannonDamage" else "入止 · $stanceBlock 格挡"
                else->if(awake==3)"已锻造盔甲 "+n("built")+"/6 · 伤害 $soulDamage" else ""
            }
            if(next.isNotEmpty())Text(next,color=ashMint)
            if(skillPrice>=0)Text("$actionName · $skillPrice 能量"+if(route(0,2))" · 预计基础伤害 $burnFormula" else "")
            Text("普攻 ${n("basic")} 次  ·  暴击 $critChance%"+when(job){
                2->"  ·  闪避 $dodgeChance%"
                3->if(awake==2)"  ·  形态 "+listOf("无","戈","止")[form] else if(n("loaded")==1)"  ·  已蓄力" else ""
                4->"  ·  锋芒 "+n("sharp")
                else->""
            })
            Text(signs(true))
        }
        for(i in listOf(3,5)){
            val count=n(if(i==3)"pot" else "large")
            if(count>0)TownAction((if(i==3)"小药" else "大药")+" ×$count · 回复 "+potion(i==5),hp<n("max")&&(phase!="fight"||allowed(i))){
                update{if(phase=="fight")act(i) else drink(i==5)}
            }
        }
        if(n("pact")>0)Text("恶魔诅咒 · "+curses[n("pact")-1],color=ashRed)
        for(i in 0..3)if(n("hex$i")>0)Text(hexNames[i]+" ×"+n("hex$i")+" · "+hexText[i],color=ashRed)
        if(n("strength")>0)Text("磨刀 · 本局力量 +"+n("strength"))
        if(n("permaPlate")>0)Text("熔炼 · 本局初始盔甲 +"+n("permaPlate"))
        if(n("sharpen")>0)Text("临时磨刀 · 首次普攻 +5，剩 ${n("sharpen")} 战")
        if(n("smelt")>0)Text("熔炼 · 初始盔甲 +2，剩 ${n("smelt")} 战")
        Text("本局遗物",color=ashGold)
        if((1..36).none{owns(it)})Text("尚未获得遗物。")
        for(id in (1..36).filter{owns(it)}.sortedByDescending{n("item$it")})RelicDetails(item(id))
        val end=n("journal")
        if(end>0)Text("最近动作",color=ashGold)
        for(i in end downTo maxOf(end-5,1))Text(data.optString("log"+i%6),fontSize=13.sp)
    }
}

@Composable
internal fun ForgeRoom(run:Tower,friend:Boolean,update:TowerUpdate){
    with(run){
        fun go(i:Int)=update{choose(i,friend)}
        val gold=n("gold")
        Text("生命 $hp/${n("max")}   ·   $gold 金   ·   药袋 ${n("pot")+n("large")}/2",color=ashMint)
        if(message.isNotEmpty())Text(message,fontSize=14.sp)
        when(phase){
            "awaken"->{
                Text("第一幕 · 选择觉醒",color=ashGold)
                for(i in 0..1){
                    val k=n("option$i")
                    val b=blessing(job,k)
                    Text(b.effect)
                    Text("第三幕强化 · "+if(k==4)b.upgrade.split("。")[job] else b.upgrade,fontSize=13.sp,color=ashMint)
                    TownAction("选择 "+b.title){go(k)}
                }
            }
            "loot"->{
                if(floor==30)Text("已强化 · "+blessing(job,awake).title,color=ashGold)
                for(i in 0..2){
                    val id=n("pick$i")
                    if(id>0){
                        RelicDetails(item(id))
                        TownAction(if(relicCost==0)"收下" else "购买 · $relicCost 金",gold>=relicCost){go(i)}
                    }
                }
                TownAction("放弃 · +6 金"){go(3)}
            }
            "market"->{
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    TownAction("离店"){go(99)}
                    if(n("shopRolls")<2)TownAction("刷新 · $refreshCost 金"){go(8)}
                }
                var tab by remember{mutableIntStateOf(0)}
                Choices(listOf("遗物","药柜","净化","出售"),tab){tab=it}
                when(tab){
                    0->for(i in 0..5){
                        val id=n("slot$i")
                        if(id<0)Text("售罄",color=ashInk.copy(.5f))
                        if(id<=0)continue
                        RelicDetails(item(id))
                        if(i==5){
                            val curse=n("hexShop")
                            Text("代价 · "+hexNames[curse]+" +1（当前 "+n("hex$curse")+"）"+hexText[curse],color=ashRed)
                        }
                        TownAction((if(i==5)"接受诅咒并购买" else "购买")+" · "+shopPrice(i)+" 金"){go(i)}
                    }
                    1->for(i in 6..7){
                        val sold=n("bought$i")==level+1
                        TownAction((if(i==6)"小药 10 金" else "大药 18 金")+if(sold)" · 售罄" else " · 回复 "+potion(i==7),!sold){go(i)}
                    }
                    2->{
                        if(hexCount==0)Text("没有普通诅咒。")
                        if(n("cleanCount")>=2)Text("本店已净化两次。")
                    }
                    3->{
                        if(n("sold")>0)Text("本店已收购一件遗物。")
                        else if((1..36).none{owns(it)})Text("没有可出售的遗物。")
                        else for(i in 1..36)if(owns(i))TownAction("出售 "+item(i).title+" · "+sellPrice(i)+" 金",i!=35||n("saved")==0){go(i+100)}
                    }
                }
                if(tab==2&&n("cleanCount")<2)for(i in 0..3)if(n("hex$i")>0)
                    TownAction("净化 "+hexNames[i]+" · "+(18+8*n("cleanCount"))+" 金"){go(10+i)}
            }
            "camp"->{
                Text("篝火 · 只能选一项",color=ashGold)
                TownAction("休息 · 恢复 "+campHeal+" 生命"){go(0)}
                TownAction("磨刀 · 本局力量 +2"){go(1)}
                for(i in 0..3)if(n("hex$i")>0)TownAction("驱咒 · "+hexNames[i]+" −1"){go(10+i)}
                if(job==4)for(i in 1..36)if(owns(i)&&item(i).rarity<2)
                    TownAction("熔掉 "+item(i).title+" · 本局初始盔甲 +5"){go(i+100)}
            }
            "event"->{
                val row=stories[n("story")]
                Text(row[0],color=ashGold);Text(row[1])
                for(i in 0..1)TownAction(eventLabel(i,friend)){go(i)}
                if(owns(34)&&n("peek")==0)TownAction("迷途罗盘 · 预览另一件奇遇"){go(3)}
                val alt=n("alternate")-1
                if(alt in stories.indices&&owns(34)){
                    Text("迷途罗盘 · "+stories[alt][0],color=ashGold)
                    Text(stories[alt][1])
                    for(i in 0..1)Text(eventLabel(i,friend,alt),fontSize=13.sp)
                    TownAction("换成这件奇遇"){go(4)}
                }
                TownAction("离开"){go(2)}
            }
            "victory"->{
                TownAction("继续追星 · 无尽"){go(0)}
                TownAction("带星图回家"){go(1)}
            }
        }
    }
}

package com.asmrhelper.ui.games

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.asmrhelper.ui.components.FrostedAlertDialog

private val creatureSymbols by lazy {
    with(Icons.Outlined) { listOf(
        PestControlRodent, Lightbulb, BugReport, MoneyOff,
        Grass, Science, Park, EmojiNature,
        Notifications, ContentCopy, Church, LocalFireDepartment,
        Whatshot, Hardware, Air, Shield,
        Grain, Flare, FilterNone, Moving
    ) }
}
private fun Tower.paths(c:Int)=if(split(c))0..1 else 0..0
private fun Tower.nodeY(c:Int,lane:Int)=if(!split(c))78 else if(lane==0)41 else 115

@Composable
internal fun RegionMap(run:Tower,update:TowerUpdate){
    with(run){
        val scroll=rememberScrollState()
        val density=LocalDensity.current
        var column by remember(level,step){mutableIntStateOf(step)}
        var lane by remember(level,step){mutableIntStateOf(if(phase!="route")n("path$step").coerceAtLeast(0)
            else if(canEnter(step,0))0 else 1)}
        val start=floor-step
        LaunchedEffect(start,step){scroll.scrollTo(with(density){((step-2)*68).coerceAtLeast(0).dp.roundToPx()})}
        Text(regions[zone]+"  ·  $start–${start+9} 层"+if(n("cat")==1)"    🐾" else "",color=ashGold)
        if(floor<=3)Text("左右滑动查看路线，点选节点后进入。",fontSize=12.sp,color=ashInk.copy(.7f))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xff29253a))
            .horizontalScroll(scroll)){
            Box(Modifier.width(680.dp).height(184.dp)){
                Canvas(Modifier.fillMaxSize()){
                    fun point(c:Int,i:Int)=Offset((34+c*68).dp.toPx(),nodeY(c,i).dp.toPx())
                    for(c in 0..8)for(i in paths(c))for(j in paths(c+1)){
                        if(split(c)&&split(c+1)&&i!=j)continue
                        val walked=n("path$c")==i&&n("path${c+1}")==j
                        val next=c+1==step && n("path$c")==i && canEnter(c+1,j)
                        val active=walked||next
                        drawLine(if(active)ashMint else ashInk.copy(.2f),point(c,i),point(c+1,j),
                            (if(active)2.dp else 1.dp).toPx())
                    }
                }
                for(c in 0..9){
                    Text((start+c).toString(),modifier=Modifier.offset((68*c).dp,150.dp).width(68.dp),
                        textAlign=TextAlign.Center,color=if(c==step)ashGold else ashInk.copy(.65f),fontSize=12.sp)
                    for(i in paths(c)){
                        val type=node(c,i)/10
                        val visited=n("path$c")==i
                        val available=canEnter(c,i)
                        val selected=column==c&&lane==i
                        val rim=when{selected->ashGold;visited||available->ashMint
                            type==1||type==2->ashRed;else->ashInk.copy(.4f)}
                        val card=if(type==2)RoundedCornerShape(12.dp) else CircleShape
                        Box(Modifier.offset((10+c*68).dp,(nodeY(c,i)-24).dp).size(48.dp).clip(card)
                            .background(if(visited)Color(0xff355056) else Color(0xff342e47))
                            .border(if(selected)2.dp else 1.dp,rim,card)
                            .clickable{column=c;lane=i},contentAlignment=Alignment.Center){
                            Text(when(type){0->"战";1->"精";2->"王";3->"？";4->"💰";5->"🔥";else->rooms[type]},
                                fontSize=if(type<4)16.sp else 12.sp,color=rim,maxLines=1)
                        }
                    }
                }
            }
        }
        val id=node(column,lane)
        val type=id/10
        val label=when(type){
            0->creatures[zone*4+id%10]+" · "+tricks[zone*4+id%10]
            1->"精英 · "+foes[zone]
            2->bosses[zone]+if(rank==5&&start==41)" → "+bosses[3] else ""
            3->if(n("preview")==1||n("path$column")==lane)stories[n("event$lane")][0] else "未知奇遇"
            else->rooms[type]
        }
        Text("第 ${start+column} 层   $label",color=if(type==1||type==2)ashRed else ashInk)
        if(modern)Text(when(type){0->beastNotes[zone*4+id%10];1->beastNotes[20+zone];2->bossHints[zone];3->"可跳过的奇遇";4->"买卖、药剂与净化";5->"休息、磨刀或驱咒";else->"选择一件遗物"},fontSize=13.sp)
        if(phase=="route"){
            if(canEnter(column,lane))TownAction("进入这一层  ›"){update{choose(lane)}}
            else TownAction("回到当前岔路"){column=step;lane=if(canEnter(step,0))0 else 1}
        }else Text("当前房间结束后才能前进。",fontSize=13.sp,color=ashInk.copy(.7f))
    }
}

@Composable
internal fun Meter(value:Int,full:Int,ink:Color){
    LinearProgressIndicator(progress={ (value.toFloat()/full.coerceAtLeast(1)).coerceIn(0f,1f) },
        modifier=Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),color=ink,trackColor=ink.copy(.15f))
}

@Composable
internal fun EnemyCard(run:Tower){
    with(run){
        val name=when{fifty->foeName;boss->bosses[zone];else->foes[zone]}
        var preview by remember(floor,name){mutableStateOf(false)}
        val path=enemyPath(if(fifty)foeZone else zone,boss)
        if(preview)FrostedAlertDialog(onDismissRequest={preview=false},
            title={Text(name)},text={
                Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
                    if(modern&&room==0)Icon(creatureSymbols[kind],name,Modifier.size(56.dp))
                    else TownFrame(path,Modifier.fillMaxWidth().height(190.dp),description=name)
                    Text(if(modern)foeNote+"\n"+intentLine else if(fifty)hint else move)
                }
            },confirmButton={TextButton(onClick={preview=false}){Text("返回")}})
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ashRed.copy(.07f)).padding(12.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            if(!fifty||room>0)TownFrame(path,Modifier.size(88.dp).clip(RoundedCornerShape(12.dp))
                .clickable{preview=true},description=name)
            else Box(Modifier.size(56.dp).background(ashRed.copy(.10f),CircleShape).clickable(enabled=modern){preview=true},contentAlignment=Alignment.Center){
                Icon(creatureSymbols[kind],null,Modifier.size(30.dp),tint=ashRed)
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                Text((if(boss)"守门人" else if(room==1)"精英" else "敌方")+" · $name",color=ashRed,fontWeight=FontWeight.Bold)
                Text("$enemy / ${n("full")}"+if(n("shield")>0)"   格挡 ${n("shield")}" else "",fontSize=13.sp)
                Meter(enemy,n("full"),ashRed)
                if(modern)Text(intentLine,fontSize=14.sp) else Text((if(fifty)intentName else move)+"  ·  预计 ${if(fifty)threat else danger} 伤",fontSize=14.sp)
                if(!modern&&fifty && passiveLoss>0)Text("另有持续伤害 $passiveLoss",color=ashRed,fontSize=12.sp)
                if(!modern&&n("fire")+n("poison")+n("ice")>0)Text("毒 ${n("poison")}  火 ${n("fire")}  冰 ${n("ice")}",fontSize=12.sp)
            }
        }
        if(modern){ForgeIntent(run);return}
        Text(message,color=ashGold,fontSize=14.sp)
        if(fifty && readGuard)Text("识破 · 连续格挡，本轮格挡基础值 −4",color=ashRed,fontSize=13.sp)
        if(fifty && sealedTurn)Text("迟滞 · 首轮无法行动",color=ashRed)
        if(fifty&&room>0)Text(hint,color=ashInk.copy(.72f),fontSize=13.sp)
        if(!fifty&&angry)Text("二阶段 · "+listOf("碎甲","再生","沉默","灼伤","噬魔")[zone],color=ashRed)
        Sideline(6,if(hp<16)2 else if(boss)1 else 0,"听脚步。它要换招了。","~别逞强，把药用掉。")
    }
}

@Composable
internal fun PlayerActions(run:Tower, update:TowerUpdate){
    if(run.modern)return ForgeControls(run,update)
    with(run){
        var tip by remember(floor,n("turn"),n("secondBoss")){mutableStateOf("")}
        val color=if(hp*4<=n("max"))ashRed else ashMint
        Column(Modifier.fillMaxWidth().heightIn(max=275.dp).verticalScroll(rememberScrollState())
            .clip(RoundedCornerShape(16.dp)).background(ashMint.copy(.07f)).padding(12.dp),
            verticalArrangement=Arrangement.spacedBy(8.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Text("我方   $hp/${n("max")}   甲 ${n("armor")}",color=color,modifier=Modifier.weight(1f))
                Text("第 ${n("turn")} 回合",fontSize=12.sp)
            }
            Meter(hp,n("max"),color)
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Text("行动 ${n("ap")}   攻 ${n("power")}   防 ${n("def")}   魔 ${n("magic")}",fontSize=13.sp)
                @Composable fun state(mark:String,value:Int,description:String){
                    if(value>0)Text("$mark$value",color=ashGold,fontSize=13.sp,modifier=Modifier.clickable{
                        tip=if(tip==description)"" else description})
                }
                state("弱",n("frail"),"本轮造成的直伤 −25%")
                state("伤",n("vulnerable"),"本轮承受的攻击 +25%")
                state("封",n("silence"),"本轮技能被封锁")
                state("抗",n("control"),"无法冻结或闪避的剩余回合")
                state("毒",n("venom"),"本轮结束受到毒伤，随后衰减")
                state("灼",n("burn"),"本轮结束受到灼伤")
                if(fifty && job==1)state("疲",maxOf(n("lastSkill"),n("skillUsed")),"连续使用血刃，伤害降低且不再加甲")
                state("咒",n("curse"),"普通诅咒每轮造成反噬")
                if(n("pact")>0)state("契",n("pact"),curses[n("pact")-1])
            }
            if(tip.isNotEmpty())Text(tip,color=ashGold,fontSize=12.sp)
            val labels=listOf("攻击 1","格挡 1","技能 2","药 ×${n("pot")}")
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                labels.forEachIndexed{i,label->
                    val enabled=if(fifty)canAct(i) else i==3 || n("ap")>=(if(i==2)2 else 1)
                    Box(Modifier.weight(1f).heightIn(min=46.dp).clip(RoundedCornerShape(10.dp))
                        .background(ashMint.copy(if(enabled).17f else .04f))
                        .clickable(enabled=enabled){update{act(i)}},contentAlignment=Alignment.Center){
                        Text(label,color=if(enabled)ashMint else ashInk.copy(.38f),fontSize=13.sp)
                    }
                }
            }
            Row(verticalAlignment=Alignment.CenterVertically){
                Text(if(has(10))"沉默之书 · 禁技" else if(fifty)abilities[job]+"\n格挡 +$guardValue" else jobInfo[job],
                    modifier=Modifier.weight(1f),fontSize=12.sp,lineHeight=17.sp)
                TownAction(if(fifty&&sealedTurn)"结算首轮  ›" else "结束回合  ›"){update{act(4)}}
            }
        }
    }
}

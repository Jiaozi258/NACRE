package com.asmrhelper.ui.games

import kotlin.math.*
import kotlin.random.Random

internal val startingLife = intArrayOf(82,70,76,78,80)
internal val curses = listOf("迟滞 · 首领首轮无法行动", "血契 · 生命上限 −15%", "厄运 · 每战首轮虚弱或易伤")
internal val ranks = listOf("初入高塔", "敌人生命 +10%，攻击 +8%", "每区两场精英，金币减少，额外精英的遗物需 28 金",
    "出发时选择恶魔诅咒", "出发时损失上限的 10% 生命", "塔顶连战两位首领，中途无补给")
internal val abilities = listOf("盾击 · 格挡后反击", "血刃 · 以血换伤", "影步 · 闪避", "星霜 · 冻结", "锻击 · 临时护甲")
internal val Tower.rank get() = n("rank")
internal val Tower.step get() = (floor - 1) % 10
internal val Tower.level get() = (floor - 1) / 10
internal val Tower.sealedTurn get() = boss && n("pact")==1 && n("turn")==1
// The additional elite carries a trade, not a second free relic.
internal val Tower.tradeCost get()=if(rank>=2 && room==1 && step==8)28 else 0
internal val Tower.offers get() = if(room==1 && rank>=2 && n("rare")==0) 2 else 3

internal fun Tower.startClimb(hero:Int, difficulty:Int, pact:Int=0) {
    require(hero in jobs.indices && difficulty in 0..5 && (difficulty<3 || pact in 1..3))
    require(phase=="start")
    put("layout",50); put("job",hero); put("rank",difficulty)
    put("pact",if(difficulty>=3)pact else 0)
    val life=if(n("pact")==2)(startingLife[hero]*.85).roundToInt() else startingLife[hero]
    put("max",life);put("hp",life-if(rank>=4)(life*.1).roundToInt() else 0)
    put("power",6);put("gold",16);put("pot",1);put("floor",1)
    buildRegion()
    change("route")
    climbChoice(0,false)
}

// A ten-column map, encoded once per region. A fork stays on its own lane
// through the second column, then rejoins. The save holds no UI or bitmap data.
internal fun Tower.buildRegion() {
    val roll=Random(rng.nextInt())
    val first=if(roll.nextBoolean())2 else 3
    val second=if(roll.nextBoolean())6 else 7
    val elite=if(roll.nextBoolean())4 else 5
    put("first",first); put("second",second)
    put("smith",0);put("cat",0);put("preview",0);put("coupon",0)
    for(c in 0..9){
        val split=c==first-1 || c==first || c==second-1 || c==second
        val type=when(c){
            9->2
            first->3
            second->if(roll.nextBoolean())5 else 6
            elite->1
            8->if(rank>=2)1 else 0
            else->0
        }
        val variant=roll.nextInt(4)
        val alternate=when(c){
            first->if(roll.nextBoolean())4 else 3
            second->if(roll.nextBoolean())8 else 9
            else->type
        }
        put("node$c",type*10+variant)
        put("alt$c",if(split)alternate*10+(variant+roll.nextInt(1,4))%4 else -1)
        put("path$c",-1)
    }
    fun event():Int = when(roll.nextInt(10)) {
        in 0..3 -> 80+zone*4+roll.nextInt(4)
        4 -> 100+roll.nextInt(4)
        5 -> 60+roll.nextInt(20)
        else -> zone*12+roll.nextInt(12)
    }
    val a=event()
    put("event0",a)
    val b=event()
    put("event1",if(a==b) (if(a==100)101 else 100) else b)
    // The constellation only appears before a later, still concealed event.
    if(zone==4 && n("alt$second")/10==8 && roll.nextInt(3)==0) {
        put("event0",104)
        put("alt$second",30)
        put("event1",100+roll.nextInt(4))
        if(n("alt$first")/10==3) put("alt$first",40)
    }
}
internal fun Tower.split(c:Int)=c in 0..9 && n("alt$c")>=0
internal fun Tower.node(c:Int,lane:Int)=n(if(lane==0)"node$c" else "alt$c")
internal fun Tower.canEnter(c:Int,lane:Int):Boolean {
    if(!fifty || phase!="route" || c!=step || lane !in 0..1 || lane==1&&!split(c))return false
    return !split(c) || !split(c-1) || n("path${c-1}")==lane
}

internal fun Tower.advanceClimb(){
    if(hp<=0)return
    if(floor==50 && n("endless")==0){
        change("victory"); tell("星图铺开了。最亮的那一点，是镇上的灯。"); return
    }
    add("floor",1)
    if(step==0){
        buildRegion()
        if(level<=4)add("power",1)
        heal(bonus(64,10))
        if(has(12)) { add("max",3);heal(3) }
    }
    change("route")
}

private fun Tower.beginNode(lane:Int){
    if(!canEnter(step,lane))return
    put("path$step",lane)
    val id=node(step,lane)
    put("room",id/10);put("variant",id%10);put("secondBoss",0);put("rare",0)
    if(room<=2){startEncounter();return}
    change("room")
    if(room==3){
        val event=n("event$lane")
        put("story",event);put("saw$event",1)
    }
    tell(rooms[room]+" · "+regions[zone])
}

internal fun Tower.climbChoice(i:Int,friend:Boolean){
    when(phase){
        "route"->beginNode(i)
        "loot"->{
            if(i==3) { add("gold",6);tell("留下遗物，得到 6 金。") }
            else {
                if(i !in 0 until offers)return
                val item=n("pick$i")
                if(item !in relics.indices || has(item) || n("gold")<tradeCost)return
                add("gold",-tradeCost)
                grant(item);tell("获得 "+relics[item][0])
            }
            if(boss)change("supply") else advanceClimb()
        }
        "supply"->{
            when(i){
                0->{heal(16);tell("休整 · 恢复 16 生命")}
                1->{add("pot",1);tell("带走一瓶药。")}
                2->{add("gold",18);tell("收下 18 金。")}
                else->return
            }
            advanceClimb()
        }
        "room"->climbRoom(i,friend)
        "victory"->when(i){
            0->{put("endless",1);advanceClimb()}
            1->change("retired")
        }
    }
}

internal fun Tower.smelting(index:Int):Boolean {
    if(!fifty || phase!="route" || job!=4 || !has(index) || index !in relics.indices ||
        n("smith")>0 || n("forge")>=3)return false
    drop(index); enhance(true)
    tell("熔炼了"+relics[index][0]+"，攻击 +1。")
    return true
}

internal fun Tower.enhance(attack:Boolean) {
    put("smith",1);add("forge",1)
    if(attack)add("power",1+bonus(59,1)) else add("def",1)
    if(has(11))add("max",4)
    if(job==4)heal(4)
}

internal fun Tower.offerRelics(){
    change("loot")
    val pool=if(n("rare")==1) listOf(8,11,14,16,30,37,48,49,65,74) else relics.indices.toList()
    val options=pool.filterNot(::has).shuffled(rng).toMutableList()
    if(options.size<3)options+=relics.indices.filter{!has(it)&&it !in options}.shuffled(rng)
    for(i in 0..2)put("pick$i",options.getOrNull(i)?:-1)
}

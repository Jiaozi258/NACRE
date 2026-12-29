package com.asmrhelper.ui.games

import kotlin.math.*

internal val Tower.modern get()=n("edition")==299
internal val Tower.awake get()=n("awake")
internal val Tower.up get()=n("up")==1
internal fun Tower.owns(i:Int)=n("item$i")>0
internal fun Tower.item(i:Int)=heirloom(job,i)
internal fun Tower.perk(i:Int,v:Int)=if(owns(i))v else 0
internal fun Tower.route(j:Int,a:Int)=job==j && awake==a
internal fun Tower.once(key:String):Boolean {
    if(n(key)>0)return false
    put(key,1)
    return true
}
internal fun Tower.say(id:Int){
    if(id in 5..23 && n("said$id")>0)return
    if(id in 5..23)put("said$id",1)
    put("line",id);add("speech",1)
}
internal val Tower.hexCount get()=n("hex0")+n("hex1")+n("hex2")+n("hex3")
private val maxHex=intArrayOf(3,2,1,2)
internal fun Tower.give(id:Int){
    if(id !in 1..36 || owns(id))return
    add("order",1);put("item$id",n("order"))
    put("foundNew${if(id>24)5 else job}_$id",1)
    if(item(id).rarity==2)say(25)
}
internal fun Tower.acquireHex(type:Int):Boolean{
    if(type !in 0..3||hexCount>=3||n("hex$type")>=maxHex[type])return false
    add("hex$type",1);say(28);return true
}
internal val Tower.weapon get()=if(awake==4)(n("power")*1.1).roundToInt() else n("power")
internal val Tower.bagSpace get()=n("pot")+n("large")<2
internal fun Tower.potion(big:Boolean)=max(1,(if(big)20 else 12)-3*n("hex3")+if(owns(26)&&n("bagUsed")==0)6 else 0)
internal fun Tower.drink(big:Boolean){
    val key=if(big)"large" else "pot"
    if(n(key)==0||hp>=n("max") || phase=="fight" && (n("drank")==1||stunned))return
    val value=potion(big)
    add(key,-1);heal(value)
    if(owns(26))put("bagUsed",1)
    if(phase=="fight")put("drank",1)
    tell("饮药 · 回复 $value")
}
internal val Tower.campHeal get()=(n("max")*.20).roundToInt()+perk(30,6)+gear(4,10,3)
internal fun Tower.startForge(hero:Int,difficulty:Int,pact:Int=0){
    require(phase=="start" && hero in 0..4 && difficulty in 0..5 && (difficulty<3||pact in 1..3))
    put("edition",299);put("layout",50);put("job",hero);put("rank",difficulty)
    put("pact",if(rank>=3)pact else 0)
    val life=if(n("pact")==2)(forgeHP[job]*.85).roundToInt() else forgeHP[job]
    put("max",life);put("hp",life-if(rank>=4)(life*.1).roundToInt() else 0)
    put("floor",1);put("power",6);put("gold",16);put("pot",1)
    drawRegion()
    change("route")
    selectForge(0)
    say(1)
}

private val regionFlags="bagUsed firstCash boxRebate stamp saleBonus peek coal shopRolls cleanCount sold repair".split(" ")
internal fun Tower.drawRegion(){
    for(k in regionFlags)put(k,0)
    // Reserve the two shared stops before branching. Swap the optional room
    // across one fork, keeping the same quotas on every valid path.
    val pairs=mutableListOf<Pair<Int,Int>>()
    for(shop in 2..7)for(camp in 3..8)if(abs(shop-camp)>1)pairs.add(shop to camp)
    val (shop,camp)=pairs.random(rng)
    val free=(1..8).filter{it!=shop&&it!=camp}
    val fork=free.filter{it+1 in free}.random(rng)
    val rest=free.filter{it!=fork&&it!=fork+1}
    val elites=rest.flatMap{a->if(rank<2)listOf(a to -1) else rest.filter{it>a+1}.map{a to it}}.random(rng)
    put("extraElite",elites.second)
    val optional=rng.nextBoolean()
    val other=if(rng.nextBoolean())6 else 3
    val split=mutableSetOf(fork,fork+1)
    for(c in rest.shuffled(rng)){
        if(split.size>=4||!rng.nextBoolean()||c-1 in split||c+1 in split)continue
        split.add(c)
    }
    for(c in 0..9){
        val type=when(c){shop->4;camp->5;9->2;elites.first,elites.second->1
            fork->if(optional)3 else 0;fork+1->if(optional)0 else 3;else->0}
        val variant=rng.nextInt(4)
        val bottom=if(c==fork||c==fork+1){if(type==3)0 else other}else type
        put("node$c",10*type+variant)
        put("alt$c",if(c in split)10*bottom+(variant+rng.nextInt(1,4))%4 else -1)
        put("path$c",-1)
    }
    put("shop",shop);put("camp",camp);put("preview",n("previewNext"));put("previewNext",0);put("cat",0)
    put("event0",eventDraw());put("event1",eventDraw())
}
private fun Tower.eventDraw():Int=when(rng.nextInt(10)){
    in 0..3->80+zone*4+rng.nextInt(4)
    in 4..5->100+rng.nextInt(if(zone<4)5 else 4)
    6->60+rng.nextInt(20)
    else->zone*12+rng.nextInt(12)
}
internal fun Tower.stepForge(){
    if(floor==50&&n("endless")==0){change("victory");say(40);tell("星图铺开了。最亮的那一点，是镇上的灯。");return}
    add("floor",1)
    if(step==0){
        if(level<=4)add("power",1)
        drawRegion()
    }
    change("route")
}
internal val Tower.relicCost get()=if(room==1&&step==n("extraElite")&&rank>=2)28 else 0
private fun Tower.weight(id:Int):Int {
    val path=item(id).path
    return if(awake in 1..3&&id<=24&&blessing(job,awake).title==path)2 else 1
}
private fun Tower.validItem(id:Int):Boolean {
    if(owns(id)||n("sold$id")==level+1)return false
    // Routes without a skill must not draw effects requiring one.
    if(job==0 && (awake in 1..2 && id==15 || awake==1 && id==14))return false
    return true
}
private fun Tower.rollRelic(tier:Int,pool:Int,exclude:Set<Int>):Int{
    val group=if(pool==0 && rng.nextInt(10)<7)1 else if(pool==0)2 else pool
    for(t in tier downTo 0)for(g in listOf(group,3-group)){
        val candidates=if(g==1)1..24 else 25..36
        var result=0;var total=0
        for(id in candidates)if(id !in exclude && validItem(id) && item(id).rarity==t){
            total+=weight(id)
            if(rng.nextInt(total)<weight(id))result=id
        }
        if(result>0)return result
    }
    return 0
}
internal fun Tower.reward(){
    change("loot")
    val picked=mutableSetOf<Int>()
    val amount=if(boss||room==1&&rank>=2)2 else 3
    repeat(3){i->
        val x=rng.nextInt(100)
        val tier=when{n("rare")==1->2;boss->if(x<80)2 else 1;x<10->2;x<(if(room==1)45 else 55)->1;else->0}
        val id=if(i<amount)rollRelic(tier,0,picked) else 0
        put("pick$i",id);picked.add(id)
    }
}
internal fun Tower.openShop(){
    for(i in 0..5)put("slot$i",0)
    put("hexShop",-1)
    if(level>=1&&hexCount<3&&rng.nextInt(100)<30){
        put("hexShop",(0..3).filter{n("hex$it")<maxHex[it]}.random(rng))
    }
    stock(false);say(24)
}
private fun Tower.stock(refresh:Boolean):Boolean{
    val old=(0..5).map{n("slot$it")}
    val draw=mutableSetOf<Int>()
    if(refresh)draw.addAll(old)
    var changed=false
    for(i in old.indices){
        if(refresh&&old[i]<=0||i==5&&n("hexShop")<0)continue
        val tier=when(i){0,2->0;1,3->1;5->rng.nextInt(1,3)
            else->if(rng.nextInt(100)<(if(level<2)25 else 50))2 else 1}
        val pool=if(i<2)1 else if(i<4)2 else 0
        val id=rollRelic(tier,pool,draw)
        if(id>0&&(i!=5||item(id).rarity>0)){put("slot$i",id);draw.add(id);changed=true}
    }
    return changed
}
internal fun Tower.shopPrice(slot:Int):Int{
    val id=n("slot$slot")
    if(id<=0)return 0
    val tier=item(id).rarity
    val price=when(tier){0->18;1->34;else->56}
    return if(slot==5)price/2 else price-if(job==2&&owns(10)&&tier==0&&n("stamp")==0)5 else 0
}
internal val Tower.refreshCost get()=if(job==2&&owns(17)&&n("shopRolls")==0)0 else if(n("shopRolls")==0)5 else 12
internal fun Tower.sellPrice(id:Int)=when(item(id).rarity){0->6;1->11;else->18}+
    if(job==4&&id!=17&&owns(17)&&n("saleBonus")==0)6 else 0
internal fun Tower.purchase(i:Int){
    if(phase!="market")return
    fun afford(cost:Int):Boolean{
        if(n("gold")>=cost)return true
        tell("金币不足");say(26);return false
    }
    fun charge(cost:Int){
        add("gold",-cost)
        if(cost>=30&&owns(32)&&once("boxRebate"))add("gold",6)
    }
    when(i){
        in 0..5->{
            val id=n("slot$i");val price=shopPrice(i)
            if(id<=0||owns(id)||!afford(price))return
            if(i==5&&!acquireHex(n("hexShop")))return
            if(price==13)put("stamp",1)
            charge(price);put("slot$i",-1);give(id);if(i==5)say(28);tell("购入 · "+item(id).title)
        }
        6,7->{
            val big=i==7
            val cost=if(big)18 else 10
            if(n("bought$i")==level+1||!afford(cost))return
            if(!bagSpace){tell("药袋已满，可先从背包喝药。");return}
            charge(cost);put("bought$i",level+1);add(if(big)"large" else "pot",1)
        }
        8->{
            val cost=refreshCost
            if(n("shopRolls")>=2||!afford(cost))return
            if(!stock(true)){tell("没有可替换的新品。");return}
            add("gold",-cost);add("shopRolls",1)
        }
        in 10..13->{
            val cost=18+8*n("cleanCount")
            if(n("cleanCount")>=2||n("hex${i-10}")==0||!afford(cost))return
            add("hex${i-10}",-1);add("gold",-cost);add("cleanCount",1);say(30)
        }
        in 101..136->{
            val id=i-100
            if(!owns(id)||n("sold")>0||id==35&&n("saved")>0)return
            add("gold",sellPrice(id));put("sold",1);put("sold$id",level+1);put("item$id",0);if(id<=24)say(27)
        }
        99->stepForge()
    }
}

internal fun Tower.pickBlessing(choice:Int){
    if(phase!="awaken" || choice!=n("option0") && choice!=n("option1") || awake!=0)return
    put("awake",choice)
    if(choice==4){
        val amount=(n("max")*.15).roundToInt()
        add("max",amount);heal(amount)
    }
    if(job==0&&choice in 1..2&&owns(15)){
        put("item15",0)
        val replacement=rollRelic(1,1,setOf(15))
        if(replacement>0)give(replacement) else add("gold",34)
    }
    if(job==0&&choice==1&&owns(14)){
        put("item14",0)
        val replacement=rollRelic(1,1,setOf(14,15))
        if(replacement>0)give(replacement) else add("gold",34)
    }
    tell("觉醒 · "+blessing(job,choice).title)
    reward()
}
internal fun Tower.selectForge(i:Int,friend:Boolean=false){
    when(phase){
        "route"->{
            if(!canEnter(step,i))return
            put("path$step",i)
            val code=node(step,i)
            put("room",code/10);put("variant",code%10);put("secondBoss",0);put("rare",0)
            tell(rooms[room]+" · "+regions[zone])
            when(room){
                in 0..2->forgeFight()
                3->{change("event");put("alternate",0);put("story",n("event$i"));put("saw${n("story")}",1)}
                4->{change("market");openShop()}
                5->{change("camp");if(hp*4<=n("max"))say(33)}
                6->reward()
            }
        }
        "market"->purchase(i)
        "camp"->{
            when(i){
                0->{heal(campHeal);say(31)}
                1->{
                    add("strength",2);say(32)
                    if(job==4&&owns(18)){if(bagSpace)add("pot",1) else heal(4)}
                }
                in 10..13->{if(n("hex${i-10}")==0)return;add("hex${i-10}",-1);say(30)}
                in 101..136->{
                    val id=i-100
                    if(job!=4||!owns(id)||item(id).rarity==2)return
                    put("item$id",0);add("permaPlate",5)
                }
                else->return
            }
            stepForge()
        }
        "awaken"->pickBlessing(i)
        "loot"->{
            if(i==3)add("gold",6)
            else{
                if(i !in 0..2)return
                val id=n("pick$i")
                if(id<=0||owns(id)||n("gold")<relicCost)return
                add("gold",-relicCost);give(id);tell("获得 "+item(id).title)
            }
            stepForge()
        }
        "event"->forgeEvent(i,friend)
        "victory"->when(i){0->{put("endless",1);stepForge()};1->change("retired")}
    }
}

private fun Tower.eventKey(i:Int,friend:Boolean,e:Int):Char{
    return when{
        e==104->"V-"[i]
        e==0->"BG"[i]
        e==36&&friend->"YT"[i]
        e==60->"OF"[i]
        e==69->"JP"[i]
        e>=80->stories[e][4][i]
        else->consequence(e,i)
    }
}
internal fun Tower.eventLabel(i:Int,friend:Boolean,story:Int=n("story")):String{
    val key=eventKey(i,friend,story)
    val effect=when(key){
        'B','Q'->"加战精英"+if(key=='Q')" · 稀有遗物" else ""
        'W'->"烫印 +1，换稀有遗物"
        'F'->"上限 −8，换遗物"
        'R','J'->"损 6 血换遗物"
        'O'->"交换最近获得的遗物"
        'P'->"10 金买小药"
        'X'->"清除一层普通诅咒"
        'E','N'->"下战首轮能量 +1，第二轮 −1"
        'I'->"消耗小药，下两战初始盔甲 +2"
        'T','S'->"8 金磨刀两战"
        'A','C','D','M'->"8 金换两战初始盔甲 +2"
        'U'->"8 金增加 4 上限"
        'L'->"花 6 金，半数机会取回 18 金"
        'H'->"6 金恢复 12 血"
        'V'->"下幕提前看见奇遇"
        'Z'->"在地图留下脚印"
        'Y'->"Ashe 的旧信与遗物"
        '-'->"离开"
        else->"获得 10 金"
    }
    return stories[story][2+i]+" · "+effect
}
private fun Tower.forgeEvent(i:Int,friend:Boolean){
    if(i==2){stepForge();return}
    if(i==3&&owns(34)&&once("peek")){
        val prev=n("story")
        var pick=eventDraw()
        if(pick==prev)pick=if(prev==101)102 else 101
        put("alternate",pick+1);return
    }
    if(i==4&&n("alternate")>0&&owns(34)){
        val pick=n("alternate")-1;put("alternate",0)
        put("story",pick);put("saw$pick",1);return
    }
    if(i !in 0..1)return
    val key=eventKey(i,friend,n("story"))
    val cost=when(key){'P'->10;in "TSACDMU"->8;in "LH"->6;else->0}
    if(n("gold")<cost){tell("金币不足。");return}
    if(key=='P'&&!bagSpace || key=='I'&&n("pot")==0){tell("检查药袋容量和小药数量。");return}
    add("gold",-cost)
    when(key){
        'B','Q'->{put("room",1);put("rare",if(key=='Q')1 else 0);forgeFight();return}
        'R','J','F','Y','O','W'->{
            when(key){
                'W'->{if(!acquireHex(0)){tell("诅咒已满。");return};put("rare",1)}
                'O'->{
                    val id=(1..36).filter(::owns).maxByOrNull{n("item$it")}
                    if(id==null){tell("尚无遗物。");return}
                    put("item$id",0);put("sold$id",level+1)
                }
                'Y'->put("letter",1)
                'F'->{if(n("max")<=8){tell("生命上限不足。");return};add("max",-8);heal(0)}
                else->{if(hp<=6){tell("生命不足。");return};add("hp",-6)}
            }
            reward();return
        }
        'X'->{val type=(0..3).firstOrNull{n("hex$it")>0}?:return tell("没有普通诅咒。");add("hex$type",-1);say(30)}
        'P'->add("pot",1)
        'E','N'->put("loan",1)
        'I'->{add("pot",-1);put("smelt",2)}
        'T','S'->put("sharpen",2)
        'A','C','D','M'->put("smelt",2)
        'U'->{add("max",4);heal(4)}
        'L'->if(rng.nextBoolean())add("gold",18)
        'H'->heal(12)
        'V'->put("previewNext",1)
        'Z'->{put("cat",1);say(34)}
        '-'->Unit
        else->add("gold",10)
    }
    tell(eventLabel(i,friend))
    stepForge()
}

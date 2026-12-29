package com.asmrhelper.ui.games

import kotlin.math.*

internal fun Tower.hasGear(hero:Int,id:Int)=job==hero&&owns(id)
internal fun Tower.gear(hero:Int,id:Int,v:Int)=if(hasGear(hero,id))v else 0
internal fun Tower.used(id:Int)=n("proc$id")==n("battle")
internal fun Tower.mark(id:Int){put("proc$id",n("battle"))}
internal fun Tower.proc(id:Int):Boolean{
    if(!owns(id)||used(id))return false
    mark(id);return true
}
internal val Tower.stunned get()=boss&&n("pact")==1&&n("turn")==0
internal val Tower.form get()=n("form")
internal val Tower.skillPrice get()=when(job){
    0->if(awake==1)-1 else 2
    1->if(awake==2)1 else 2
    2->if(awake!=2||n("trick")>0)-1 else if(up)0 else 1
    3->if(awake==2)if(form==2)0 else 1 else 1+n("loaded")
    else->if(awake==3)2 else 1
}
internal val Tower.actionName get()=when(job){
    0->when(awake){2->"焚城";3->"夺垒";else->"守式"}
    1->"刻痕"
    2->"障眼"
    3->if(awake==2)listOf("入戈","入止","回无")[form] else if(n("loaded")==0)"蓄力" else "炮击"
    else->when(awake){2->"鼓风";3->"铸魂";else->"淬刃"}
}
internal fun Tower.allowed(a:Int):Boolean{
    if(phase!="fight")return false
    if(a==4)return true
    if(stunned||n("limited")>0&&n("firstMove")>0)return false
    return when(a){
        0,1->basicCost(a)<=n("ap")
        2->skillPrice in 0..n("ap")&&n("silence")==0 &&
            !(route(0,2)&&burnFormula==0) &&
            !(job==2 && n("turn")!=1 && n("doubleHit")+n("doubleBlock")==0)
        3,5->n(if(a==3)"pot" else "large")>0&&hp<n("max")&&n("drank")==0
        else->false
    }
}
internal val Tower.thirdCrit get()=if(n("hits")==2)gear(0,19,60) else 0
internal val Tower.critChance get()=if(route(0,1))
    min(100,(12+(if(up)12 else 7)*n("basic")+n("addedCrit")+n("nextCrit")+thirdCrit)*(1+n("critDouble")))
    else min(100,5+n("addedCrit")+n("nextCrit")+thirdCrit)
internal val Tower.dodgeChance get()=if(job!=2)0 else min(100,(if(awake==1)40 else 16)+n("extraDodge")+if(awake==1)n("dodgesMiss")/2*20 else 0)
internal val Tower.guardAmount get()=max(0,6-n("entangle")-
        (if(n("turn")==1&&n("guards")==0)2*n("hex1") else 0))
internal val Tower.burnFire get()=if(up)(n("fire")*1.2).roundToInt() else n("fire")
internal val Tower.burnFormula get()=burnFire*min(12,n("basic")+if(hasGear(0,21)&&!used(21))2 else 0)

internal fun Tower.basicCost(action:Int)=if(action==0&&n("freeBasic")>0)0 else 1
internal val Tower.shell get()=route(1,3)&&(n("turn")==1||n("shellTurn")==n("turn")&&n("turn")>0)
internal val Tower.cannonDamage get()=if(up&&awake!=3)32 else 26
internal val Tower.stanceBlock get()=if(up)10 else 7
internal val Tower.drainDamage get()=if(up)16 else 13
internal val Tower.parryBlock get()=if(up)11 else 9
internal fun Tower.cutDamage(first:Boolean)=if(up&&(awake==4||awake==2&&first))7 else 5
internal fun Tower.cutBlock(first:Boolean)=cutDamage(first)-if(awake==2)1 else 0
internal val Tower.soulDamage get()=12+if(n("built")>=6)5 else 0
internal fun Tower.debuff(key:String,amount:Int){
    put(key,min(if(key=="weak")3 else 4,n(key)+amount))
}
internal fun Tower.resisted(action:Int)=n("learnTurns")>0&&n("learned")==action
internal val Tower.canRead get()=boss&&foeZone==1
internal val Tower.readBasic get()=canRead&&n("chain")>=3
internal val Tower.breach get()=boss&&foeZone==0&&n("defTurns")>=2
internal val Tower.intercept get()=boss&&foeZone==3&&n("prevSkill")>0&&n("strikeSkill")==0
internal val Tower.attackSkill get()=when(job){
    0->awake in 2..3
    1->true
    3->awake!=2&&n("loaded")==1
    4->awake==3
    else->false
}
private val resetFight=("turn armor plating hits basic guards poison fire freeze frail vulnerable weak open combo shield loaded "+
    "ice guardTotal tempAp bank limited nextLimit lastBell twin battleStr enemyStr enemyPlate enemyStun root brittle barrage forecast "+
    "firstMove doubleHit doubleBlock extraMark trick boost doubled critDouble nextCrit addedCrit crits misses extraDodge dodges "+
    "thorns thornSum parry form extraEnergy waitEnergy tempo blankTurn totalGuards focus sharp built savedBlock "+
    "charges manual flameTotal dealtPoison firstReal spent stolen playerFire playerPoison entangle silence playerLoss "+
    "lineOnce pierceNext guardNext hitNext guardCarry proc47 chargedCounter loanActive secondBonus prevCrit cold chain defTurns prevSkill learnTurns learned count1 count2 count3 shellTurn freeNext pairedTurns restoreNext feathers reserve bandage shots skills freeBasic leftArmor scales reenter dodgesMiss deadly waste").split(' ')
private val resetRound=("firstMove edgeShield venomHigh sunlight pierceRound turnPattern strikeSkill guards combo critRound dodgedRound armor parry drank struck activeIgnite activatedSkill "+
    "fired turnReturn firstBlind shiftGuard blockStrike bleedHit strikeBlock twice oil broken blade paired venom didBasic prickle activeEclipse doubleGuard clean restore lastBasic follow lossPlate freshPlate poisonRound cooledBonus").split(' ')

internal fun Tower.adjustGuard(amount:Int)=if(n("brittle")>0)amount*3/4 else amount
internal fun Tower.gain(amount:Int,record:Boolean=true,adjust:Boolean=true):Int{
    val value=if(adjust)adjustGuard(amount) else amount
    if(value>0){
        add("armor",value)
        if(job==3&&record)add("guardTotal",value)
    }
    return value
}
internal fun Tower.purgeBattle(){
    for(key in combatDebuffs)data.remove(key)
}
private val combatDebuffs=arrayOf("frail","vulnerable","brittle","entangle","silence","playerPoison","playerFire","root","limited","nextLimit")
internal fun Tower.freezeTarget(){
    if(n("cold")>0)debuff("weak",2)
    else {put("freeze",1);if(room==1)say(18)}
}
internal fun Tower.chill(){
    add("ice",1)
    if(n("ice")>=3){add("ice",-3);freezeTarget()}
}
internal fun Tower.temporary(amount:Int){add("ap",amount);add("tempAp",amount)}

internal fun Tower.forgeFight(){
    change("fight");add("battle",1)
    for(k in resetFight)data.remove(k)
    val life=when(room){
        0->15+zone*4+n("variant")+step%3
        1->26+zone*8+(if(step==n("extraElite"))4 else 0)
        else->46+zone*16
    }
    val full=(life*(if(rank>0)1.10 else 1.0)).roundToInt()+level/5*24
    put("full",full);put("enemy",full)
    if(room==0)put("seen$kind",1) else put("met$foeZone/$room",1)
    put("loanActive",n("loan"));put("loan",0)
    if(job==2){
        if(awake==3)put("plating",if(up)9 else 7)
        if(n("plating")==0&&owns(23)){put("plating",3);mark(23)}
        if(n("plating")==0&&owns(15))put("plating",3)
    }
    if(n("smelt")>0)add("plating",2)
    if(job==4)add("plating",n("permaPlate"))
    if(job==4&&owns(23)&&n("plating")==0)put("plating",2)
    put("initialPlate",n("plating"))
    if(job==1)put("thorns",if(awake==3)5 else perk(23,3))
    if(room==1){
        put("battleStr",gear(0,10,2))
        if(zone==3)put("enemyPlate",20)
    }
    put("turn",if(boss&&n("pact")==1)0 else 1)
    if(boss)say(if(n("secondBoss")==1)38 else 35) else if(room==1&&zone==0)say(19)
    tell("遭遇 $foeName")
    put("actionText",0);data.put("lastPlayer","");data.put("lastEnemy","")
    forgeRound()
}

private fun Tower.forgeRound(){
    val t=n("turn")
    if(t>2)put("secondBonus",0)
    if(n("turnPattern")==2)add("defTurns",1) else put("defTurns",0)
    put("prevSkill",n("strikeSkill"))
    if(n("learnTurns")>0)add("learnTurns",-1)
    if(boss&&foeZone==4&&angry&&n("learned")==0){
        val best=(1..3).maxByOrNull{n("count$it")}!!
        if(n("count$best")>0){put("learned",best);put("learnTurns",2)}
    }
    for(k in resetRound)data.remove(k)
    if(t==1&&n("pact")==3)put(if(rng.nextBoolean())"frail" else "vulnerable",1)
    put("limited",n("nextLimit"));put("nextLimit",0)
    val energy=(if(route(3,2))3 else 2)+n("bank")-if(t==2)n("loanActive") else 0
    put("ap",if(stunned)0 else energy)
    put("tempAp",0);put("bank",0)
    if(t==1)temporary(n("loanActive"))
    if(t==3)temporary(perk(31,2))
    temporary(n("extraEnergy"));put("extraEnergy",0)
    if(!stunned){
        if(t==2)add("plating",gear(4,15,2))
        gain(n("plating"));gain(n("guardCarry"))
        put("guardCarry",0)
        if(t==1)gain(perk(27,4)+(if(awake==4)3 else 0)+gear(0,7,9)+if(n("initialPlate")==0)gear(2,16,6) else 0)
        if(t==3)gain(gear(3,10,12))
        if(t==2){
            if(job==1&&n("playerLoss")<=1)gain(perk(8,5))
            if(job==1)add("thorns",perk(15,3))
            if(job==2){
                gain(perk(9,if(n("plating")==0)4 else 2))
                if(n("doubleHit")+n("doubleBlock")>0)gain(perk(13,4))
            }
            if(route(3,2))gain(perk(11,12))
        }
        if(t>=3 && hasGear(3,20)&&awake!=1&&!(awake==2&&owns(19)))hurt(4)
        if(t==3 && job==4 && proc(13))ignite(2)
        if(t==3 && job==4 && proc(21))ignite(3)
        if(t==4 && job==4 && proc(6))gain(3)
        if(t==3 && job==3)debuff("open",perk(17,2))
    }
    if(room!=0||kind!=2)put("shield",0)
    var hit=4+zone+room*2+level/5*4
    var plan="攻击"
    var move=0
    if(room==0)when(kind){
        0,16->{plan=beastSignals[kind];hit=if(kind==0)6 else 10;move=17}
        1,8,17,19->if(t%(if(kind==8)3 else 2)!=0){
            plan=if(kind==8)"钟响 · ${t%3}/3" else beastSignals[kind];hit=0
        }else{plan=tricks[kind];hit=when(kind){1->12;8->24;17->hit+9;else->hit+5};move=1}
        2->{if(t==1)put("shield",16);hit--}
        9->{plan="纸身 · 首段变 1";move=18;hit--}
        15->when((t-1)%3){
            0->{plan="架盾 · 盾击";put("shield",12+n("enemyStr"));hit=9}
            1->{plan="重击";hit=16}
            else->{plan="强化 +6";hit=0;move=19}
        }
        3->{plan="窃取 6 金";move=3}
        4->{plan="反刺 2";move=4;hit--}
        5->{plan="毒孢";move=5}
        6->{plan="缠足";move=6}
        7->{plan="吸血";move=7}
        10->if(t%3==2){plan=beastSignals[kind];move=8;hit=0}
        11->{val combo=rng.nextInt(10)<4;plan=if(combo)"自燃 · 连击" else "自燃 · 重击";hit+=if(combo)6 else 3;move=if(combo)21 else 9}
        12->{plan="灼烧";move=10}
        13->{plan="穿甲";move=2;hit-=1}
        14->{plan="扬灰";move=11}
        18->{plan="复制首招";move=12}
    }
    if(room==1)when(zone){
        0->{plan="识破 · 格挡使狼力量 +4";move=13}
        1->if(t==1){plan="缠绕";move=22;hit=0}else{plan="吸血";move=7}
        2->{plan="敲钟";move=14}
        3->{
            put("shield",n("enemyPlate"))
            when((t-1)%6){
                0->hit=16
                1->{plan="重压 · 三重诅咒";hit=10;move=23}
                2->{plan="蓄力";hit=0}
                3->{plan="熔炉重击";hit=36}
                4->{plan="休息";hit=0}
                else->{plan="强化 +6";hit=0;move=19}
            }
        }
        4->when((t-1)%3){
            0->{val forecast=rng.nextInt(1,if(skillPrice<0)3 else 4);put("forecast",forecast)
                plan="预判 · "+listOf("","普攻","格挡","技能")[forecast];move=15;hit=0}
            1->{plan="连击";hit=12;move=24}
            else->{plan="强化 +3";hit=0;move=25}
        }
    }
    if(boss){
        if(angry)hit+=2
        if(t%3==0){move=1;plan="重击";hit+=4}
        else if(t%3==2)when(foeZone){
            0->{plan="碎甲";move=2;hit-=1}
            1->{plan=if(angry)"吸血" else "荆棘";move=if(angry)7 else 4}
            2->{plan="宣判";move=16}
            3->{plan="灼烧";move=10}
            4->{plan="噬能";move=16}
        }
    }
    if(hit>0)hit+=n("enemyStr")
    if(rank>=1 && hit>0)hit=(hit*108+99)/100
    if(rank>=4&&room>0&&t>=2&&hit>0&&level>0)hit++
    if(breach)plan+=" · 破阵"
    if(stunned){hit=4;plan="先手袭击";move=0}
    put("attack",if(hit>0)hit+max(0,t-7)*2 else 0)
    put("move",move)
    if(move==17&&n("attack")!=if(kind==0)6 else 10){
        val count=strikes()
        plan=plan.substringBefore(" · ")+(0 until count).joinToString("+"," · "){hitPart(it,count).toString()}
    }
    data.put("plan",plan)
}

internal fun Tower.ignite(amount:Int){
    if(amount<=0)return
    add("fire",amount+if(job==4&&proc(21))3 else 0)
}
internal fun Tower.hurt(amount:Int){
    if(amount<=0)return
    val above=enemy*2>n("full")
    add("enemy",-min(enemy,amount))
    if(above&&enemy*2<=n("full")){
        if(boss&&job==0&&proc(18))add("plating",6)
        if(room==1&&zone==3)put("enemyStun",1)
    }
}
internal fun Tower.takeHit(amount:Int,attack:Boolean=true):Int{
    if(amount<=0||hp<=0)return 0
    var loss=amount
    if(attack){
        if(shell)loss=1
        if(job==1 && n("turn")==2 && proc(24))loss=min(loss,3)
    }
    add("hp",-loss);add("playerLoss",loss)
    if(hp<=0&&owns(35)&&n("saved")==0){put("hp",max(1,(n("max")*.2).roundToInt()));put("saved",1);gain(8)}
    if(route(1,3)&&hp>0&&hp*5<n("max")*2&&n("shellTurn")==0)put("shellTurn",n("turn")+1)
    if(hp*2<n("max")){
        if(job==2&&proc(11))add("extraDodge",20)
        if(job==4&&proc(24)){add("plating",3);gain(5)}
    }
    return loss
}
internal fun Tower.prevent(amount:Int,first:Boolean=true):Int {
    var raw=amount
    if(n("weak")>0)raw=(raw*.75).roundToInt()
    if(n("vulnerable")>0)raw=(raw*1.25).roundToInt()
    if(form==1)raw*=2
    if(awake==4)raw=(raw*.95).roundToInt()
    if(first&&job==3&&awake!=2&&owns(21)&&n("turn")==1&&!used(21))raw-=6
    return max(0,raw)
}
internal fun Tower.strikes()=when(n("move")){
    17->if(kind==0)2 else 3
    21->2
    24->1+n("barrage")
    else->1
}
internal fun Tower.hitPart(i:Int,count:Int):Int{
    val a=n("attack")
    if(n("move")==24)return if(i==0)a else 3
    if(count==3){
        val bonus=(a-10)/3
        return when(i){0->2+bonus;1->3+bonus;else->a-5-2*bonus}
    }
    return if(i==count-1)a-(count-1)*(a/count) else a/count
}
internal fun Tower.guardable(value:Int,guard:Int)=min(value,if(n("move")==2||breach)guard/2 else guard)
internal val Tower.forgeThreat get():Int{
    if(n("freeze")+n("enemyStun")>0)return 0
    var armor=n("armor");var loss=0
    val hits=strikes()
    for(i in 0 until hits){
        val damage=hitPart(i,hits)
        val hit=max(0,prevent(damage,i==0)-if(i==0&&n("feathers")>=2)10 else 0)
        val cut=guardable(hit,armor)
        armor-=cut
        val part=hit-cut
        loss+=when{
            part==0->0
            shell->1
            hasGear(1,24)&&n("turn")==2&&!used(24)&&loss==0->min(3,part)
            else->part
        }
    }
    return loss
}

internal fun Tower.flash(player:Boolean,value:String){
    if(value.isEmpty())return
    val key=if(player)"lastPlayer" else "lastEnemy"
    data.put(key,value);add(key+"Seq",1)
    add("journal",1);data.put("log"+n("journal")%6,value)
}
private fun Tower.dodged():Boolean{
    if(job!=2)return false
    val success=rng.nextInt(100)<dodgeChance
    put("extraDodge",0)
    if(!success){
        add("dodgesMiss",1)
        if(n("dodgesMiss")%2==0&&owns(2))gain(4)
        return false
    }
    add("dodges",1);put("dodgesMiss",0)
    if(n("dodges")==1)say(7)
    if(proc(1))add("hitNext",4)
    if(once("dodgedRound")){
        hurt(perk(3,2))
        if(awake==1&&up)put("twin",1)
    }
    if(proc(12)){if(n("doubleBlock")>0)gain(4) else put("doubleBlock",1)}
    if(proc(19)){if(n("doubleHit")>0)add("hitNext",5) else put("doubleHit",1)}
    if(n("dodges")==3&&owns(20))put("extraEnergy",1)
    add("plating",perk(24,2))
    return true
}
internal fun Tower.enemyBlow(amount:Int,retaliation:Boolean=false):Boolean{
    if(amount<=0||enemy<=0||hp<=0||dodged())return false
    val hits=if(retaliation)1 else strikes()
    for(i in 0 until hits){
        if(hp<=0||enemy<=0)break
        var hit=prevent(if(hits==1)amount else hitPart(i,hits))
        if(job==3&&(form==1||awake!=2&&n("turn")==1))mark(21)
        if(n("feathers")>=2){hit=max(0,hit-10);put("feathers",0)}
        val cut=guardable(hit,n("armor"));add("armor",-cut)
        val actual=takeHit(hit-cut)
        if(job==1&&actual<=1&&proc(16))add("guardCarry",5)
        when(job){
            0->{
                if(n("parry")>0){hurt(cut);if(enemy==0)say(14)}
                if(cut>0&&n("armor")==0&&owns(9))put("restoreNext",1)
                if(cut>=8&&proc(16))add("guardCarry",8)
                if(hit>0&&cut==hit&&owns(24)&&once("pierceRound"))put("pierceNext",12)
            }
            1->{
                if(cut>0&&n("armor")==0&&proc(9))debuff("weak",2)
                val thorn=n("thorns")+if(awake==3&&up&&n("activatedSkill")>0)3 else 0
                hurt(thorn+if(proc(7))3 else 0);add("thornSum",thorn)
                if(hp>0&&n("thornSum")>=10&&proc(23))heal(4)
            }
            2->if(hit>0&&cut==hit&&n("doubleGuard")>0&&owns(22))put("doubleHit",1)
        }
    }
    if(n("plating")>n("freshPlate")&&!(job==2&&proc(15))){
        add("plating",-1)
        if(job==2){
            if(proc(8))add(if(retaliation)"armor" else "guardCarry",3)
            if(n("initialPlate")>0&&n("plating")==0&&proc(16))add(if(retaliation)"armor" else "guardCarry",6)
            if(n("plating")<3&&proc(23))add("plating",2)
        }
        if(job==4){
            if(proc(8))add("hitNext",3)
            if(once("lossPlate"))hurt(perk(23,3))
        }
    }
    return true
}
private fun Tower.closePlayer(){
    if(job==1&&n("activatedSkill")==1)gain(perk(21,3))
    if(job==2){
        if(n("turn")==1&&awake!=2&&owns(21))put("doubleBlock",1)
        if(n("ap")>0&&owns(18)&&n("waste")<2){gain(9);add("waste",1)}
    }
    if(job==3){
        if(n("guards")>0&&n("didBasic")>0&&proc(16))add("guardCarry",16)
        if(n("armor")==0)gain(perk(18,6))
    }
    if(n("turn")==1&&n("firstMove")>0&&n("activatedSkill")==0)put("secondBonus",gear(0,17,8))
    if(owns(36))put("bank",(n("ap")-n("tempAp")).coerceIn(0,4))
    if(n("ice")>0)add("ice",-1)
    val p=n("poison");val f=n("fire")
    var poisonDamage=0
    repeat(if(route(1,1)&&up)2 else 1){
        if(n("poison")>0&&enemy>0){
            poisonDamage+=n("poison")
            hurt(n("poison"))
            if(!hasGear(1,11)||n("dealtPoison")>=2)add("poison",-1)
            add("dealtPoison",1)
            if(enemy==0)say(15)
        }
    }
    if(f>0&&enemy>0){
        hurt(f);add("flameTotal",f)
        if(job==4){
            if(proc(6))heal(2)
            if(n("flameTotal")>=10&&proc(22))gain(5)
        }
        put("fire",when{
            job==0&&proc(13)->f
            route(4,2)&&n("activatedSkill")>0->f-(f+2)/3
            hasGear(0,22)->max(f/2,f-3)
            else->f/2
        })
        if(enemy==0)say(16)
    }
    if(p+f>0)flash(true,listOfNotNull(if(poisonDamage>0)"毒 $poisonDamage" else null,if(f>0)"火 $f" else null).joinToString(" · "))
    if(n("hex0")>0){
        if(once("sawBacklash"))say(29)
        val save=if(proc(33))1 else 0
        takeHit(n("hex0")-save,false)
        flash(true,"烫印 −"+(n("hex0")-save)+if(save>0)" · 抵消 1" else "")
    }

}
private val playerStates=arrayOf("open","frail","vulnerable","silence","brittle")
private fun Tower.inflictWeak(amount:Int){
    add("frail",amount-if(proc(29))1 else 0)
}
private fun Tower.foeAction(){
    val before=hp
    val plan=data.optString("plan")
    val target=enemy
    if(n("enemyStun")>0||n("freeze")>0){
        val frozen=n("freeze")>0
        put("enemyStun",0)
        for(k in playerStates)if(n(k)>0)add(k,-1)
        if(frozen&&room>0)put("cold",2)
        if(frozen)put("freeze",0)
        if(frozen&&hasGear(3,20)){hurt(8);chill()}
        if(n("weak")>0)add("weak",-1)
        flash(false,if(frozen)"解冻 · 跳过行动" else "眩晕 · 跳过行动");return
    }
    if(n("cold")>0)add("cold",-1)
    val damageBefore=n("playerLoss")
    val connect=enemyBlow(n("attack"))
    val loss=min(before,n("playerLoss")-damageBefore)
    when(n("move")){
        7->if(room==1&&loss==0)say(20)
        14->if(n("nextLimit")>0)say(21)
        0->if(room==1&&zone==3&&n("turn")%6==5)say(22)
        15->if(n("barrage")==0)say(23)
    }
    for(k in playerStates)if(n(k)>0)add(k,-1)
    if(enemy>0&&hp>0)when(n("move")){
        3->if(loss>0){val v=min(6,n("gold"));add("gold",-v);add("stolen",v)}
        5->if(loss>0)add("playerPoison",2)
        6->if(connect)put("entangle",6)
        7->if(loss>0)put("enemy",min(n("full"),enemy+if(room==1)loss else min(if(boss)4 else 12,loss)))
        8->put("enemy",min(n("full"),enemy+10))
        9,21->hurt(3)
        10->if(loss>0)add("playerFire",if(boss)2 else 8)
        11->if(connect){inflictWeak(3);add("brittle",3)}
        15->{inflictWeak(1);add("vulnerable",1)}
        19->add("enemyStr",6)
        22->put("root",2)
        23->if(connect){inflictWeak(3);add("vulnerable",3);add("brittle",3)}
        24->put("barrage",0)
        25->add("enemyStr",3)
        16->if(connect){if(foeZone==2)put("silence",1) else put("vulnerable",1)}
    }
    if(n("weak")>0)add("weak",-1)
    flash(false,buildString{
        val signal=when{
            room==1&&zone==0&&n("guards")>0->beastSignals[20]
            room==1&&zone==2&&n("nextLimit")>0->beastSignals[22]
            room==1&&zone==3&&n("move")==19->beastSignals[23]
            room==0&&kind==3&&loss>0->beastSignals[kind]
            room==0&&kind==6&&connect->beastSignals[kind]
            room==0&&kind==7&&loss>0->beastSignals[kind]
            room==0&&kind==12&&loss>0->beastSignals[kind]
            room==0&&kind==14&&connect->beastSignals[kind]
            room==0&&kind==15->beastSignals[kind]
            else->plan
        }
        append(if(!connect&&n("attack")>0)"闪避" else signal)
        if(before>hp)append(" · −"+(before-hp))else if(connect)append(" · 全挡")
        if(enemy<target)append(" · 敌方 −"+(target-enemy))
    })
}
internal fun Tower.resolveRound(){
    val lostBefore=n("playerLoss")
    if(!stunned&&hp>0){
        closePlayer()
        val dot=n("playerFire")+n("playerPoison")+if(n("root")>0)10 else 0
        if(n("root")>0)add("root",-1)
        if(dot>0){
            takeHit(dot,false);put("playerFire",n("playerFire")/2)
            put("playerPoison",max(0,n("playerPoison")-1))
        }
    }
    if(enemy>0&&hp>0)foeAction()
    if(enemy>0&&hp>0){
        put("leftArmor",if(n("armor")>0)1 else 0)
        if(n("reserve")>0){add("guardCarry",min(8,n("armor")));put("reserve",0)}
        if(n("playerLoss")-lostBefore==1&&n("guards")>0)say(11)
        add("turn",1);forgeRound()
        put("restore",n("restoreNext"));put("restoreNext",0)
        if(enemy>0)return
    }
    if(hp<=0){put("hp",0);change("lost");say(39);tell("倒在第 $floor 层 · $foeName");return}
    if(n("turn")==1&&n("playerLoss")==0&&n("guards")>0&&n("line") !in 14..16)say(10)
    if(hp*5<n("max")&&n("line") !in 14..16)say(12)
    for(k in arrayOf("smelt","sharpen"))if(n(k)>0)add(k,-1)
    if(rank==5&&floor%50==0&&n("secondBoss")==0){put("secondBoss",1);forgeFight();return}
    val gold=max(1,(room+1)*(if(rank>=2)5 else 6)-2*n("hex2"))+
        if(room==0&&owns(25))5 else 0
    add("gold",gold+n("stolen"))
    tell("击败 $foeName · +$gold 金"+if(n("hex2")>0)"（空钱包 −2）" else "")
    when{
        floor==10->{
            val a=rng.nextInt(1,5);val b=rng.nextInt(1,4)
            put("option0",a);put("option1",if(b>=a)b+1 else b)
            change("awaken");say(36)
        }
        floor==30->{put("up",1);say(37);reward()}
        room>0->reward()
        else->stepForge()
    }
}

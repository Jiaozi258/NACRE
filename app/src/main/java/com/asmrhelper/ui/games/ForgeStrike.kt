package com.asmrhelper.ui.games

import kotlin.math.*

// A primary attack is the only entry point for on-hit effects. Reflections,
// afflictions and automatic block never recurse through this function.
private fun Tower.toxin(amount:Int){
    val before=n("poison")
    put("poison",min(1000000,before+amount))
    if(job==1){
        if(n("poison")>=4&&proc(3))gain(6)
        if(n("poison")>=5&&proc(12))put("poison",min(1000000,n("poison")*2))
        if(owns(19)){
            val low=max(before/3,n("venomHigh"))
            val high=n("poison")/3
            if(high>low){
                hurt((high-low)*12-if(low==0)6 else 0)
                put("venomHigh",high)
            }
        }
    }
}
private fun Tower.consumeMark(hit:Boolean):Int{
    if(job!=2)return 1
    val key=if(hit)"doubleHit" else "doubleBlock"
    if(n(key)==0)return 1
    put(key,0);add("doubled",1)
    if(proc(6))gain(2)
    if(hit && proc(14))debuff("weak",1)
    if(!hit)put("doubleGuard",1)
    if(n("boost")==0)return 2
    put("boost",0);say(17)
    put(if(hit)"doubleBlock" else "doubleHit",1)
    if(proc(21)){if(n("doubleHit")==0)put("doubleHit",1) else put("extraMark",1)}
    return 4
}
private fun Tower.spellArmor(amount:Int){
    val gained=gain(amount)
    if(job==0){
        if(gained>=8&&owns(15)&&once("clean"))purgeBattle()
        if(gained>=11&&owns(23))put("reserve",1)
    }
}
private fun Tower.hitEnemy(base:Int,basic:Boolean):Int{
    val first=n("combo")==0
    val crit=if(basic)rng.nextInt(100)<critChance else thirdCrit>0&&rng.nextInt(100)<thirdCrit
    add("hits",1);add("combo",1);put("struck",1)
    val multiplier=if(basic)consumeMark(true) else 1
    if(basic){
        add("basic",1)
        if(job==2&&n("turn")==1){put("doubleBlock",1);if(proc(5))add("guardNext",3)}
        if(job==0&&n("restore")==1){gain(2);put("restore",0)}
    }
    val twin=basic&&n("twin")>0
    if(twin)put("twin",0)
    var damage=(base+n("strength")+n("battleStr"))*multiplier
    if(crit){
        damage=(damage*if(route(0,1))1.75 else 1.5).roundToInt()
        if(!basic)put("critRound",1)
    }
    if(form==1)damage*=2
    if(n("open")>0)damage=(damage*1.25).roundToInt()
    if(n("frail")>0)damage=damage*3/4
    if(basic){
        if(n("sharpen")>0&&n("basic")==1)damage+=5
        if(n("turn")==3&&proc(28))damage+=3
        damage+=n("hitNext")+n("secondBonus");put("secondBonus",0);put("hitNext",0)
    }
    var through=n("pierceNext");put("pierceNext",0)
    when(job){
        0->if(basic){
            if(!crit){
                if(proc(1))put("nextCrit",15) else put("nextCrit",0)
                if(owns(11)&&n("misses")<2)add("addedCrit",8)
                add("misses",1)
            }else{
                put("nextCrit",0);add("crits",1)
                if(awake==1&&n("critRound")==0){
                    gain(3)
                }
                put("critRound",1)
                if(proc(2))gain(3)
                if(owns(20))put("feathers",min(2,n("feathers")+1))
                if(n("prevCrit")==1)say(13)
            }
            put("prevCrit",if(crit)1 else 0)
            if(awake==1){
                if(n("critDouble")==0&&rng.nextInt(100)<3*n("basic"))put("critDouble",1)
            }
            if(n("lastBasic")==1&&once("twice"))damage+=perk(3,3)
            if(n("fire")>0&&owns(5)&&once("oil"))ignite(1)
            if(awake==2){if(n("didBasic")==0)ignite(2);if(n("basic")%3==0)ignite(2)}
            if(n("basic")%3==0)ignite(perk(6,3))
            if(awake!=2&&n("basic")==4)ignite(perk(21,5))
        }
        1->{
            if(n("combo")==2)damage+=perk(6,4)
            if(enemy*2>n("full")&&proc(10)){damage+=3;debuff("open",1)}
            if(first&&listOf("poison","weak","open").count{n(it)>0}>=2)damage+=perk(18,3)
            if(!basic){
                if(proc(4))through+=3
                if(n("weak")>0&&owns(5)&&n("bandage")<2){heal(2);add("bandage",1)}
                if(n("didBasic")==1&&once("paired"))damage+=perk(13,4)
                if(n("activatedSkill")==2)damage+=perk(21,3)
                if(owns(22)&&n("skills")==3)put("freeBasic",1)
                if(owns(20)&&once("venom"))toxin(if(n("poison")==0)4 else n("poison")/2)
            }
        }
        2->if(multiplier>1 && awake==4&&up&&n("turn")==1&&n("doubled")==1)damage+=5
        3->{
            if(basic){
                if(n("guards")>0&&once("blockStrike"))damage+=perk(7,4)
                if(awake==2&&form==2&&owns(19))chill()
                if(awake==2&&proc(2))through+=3
            }else{
                if(n("shots")==1&&n("attack")>0&&owns(19))damage*=2
                if(proc(2))through+=4
                if(n("shots")==2)gain(perk(22,10))
            }
            if(n("freeze")>0)damage+=perk(3,3)
            else if(awake!=1&&n("basic")==2&&basic)damage+=perk(3,2)
            if(awake==3&&n("combo")<=2)gain(2)
            if(n("hits")%3==0)gain(perk(9,4))
            damage+=n("scales");put("scales",0)
        }
        4->{
            if(n("shield")>0 && proc(9))put("shield",max(0,n("shield")-4))
            if(basic){
                val edge=n("sharp")
                damage+=edge;put("sharp",0)
                if(edge>0&&proc(2))put("sharp",2)
                if(edge>=5&&proc(12))gain(4)
                if(edge>0&&awake==1&&once("edgeShield"))gain(2)
                if(edge>=7&&proc(19))add("sharp",4)
                if(edge>0&&proc(20)){val extra=min(7,edge);damage+=extra;through+=extra}
                if(awake in 2..3){
                    if(proc(1))damage+=2
                    if(n("basic")==3)gain(perk(12,4))
                    if(crit&&proc(19))damage+=6
                }
            }
            if(awake in 2..3&&proc(2))damage+=2
            if(basic&&n("initialPlate")==0&&n("turn")==1&&proc(8))damage+=2
            if(n("fire")>0&&proc(13))ignite(2)
            if(basic&&proc(4))ignite(2)
        }
    }
    if(basic&&readBasic)damage=(damage*.70).roundToInt()
    if(resisted(if(basic)1 else 3))damage=(damage*.75).roundToInt()
    var dealt=0
    repeat(if(twin)2 else 1){part->
        if(enemy<=0)return@repeat
        val raw=if(n("move")==18&&first&&part==0)1 else damage+if(twin)4 else 0
        val shield=n("shield")
        val blocked=min(max(0,shield-through),raw)
        add("shield",-blocked)
        if(n("enemyPlate")>0)add("enemyPlate",-1)
        if(shield>0&&n("shield")==0&&job==0&&once("broken"))gain(perk(8,3))
        val actual=min(enemy,raw-blocked)
        dealt+=actual
        hurt(actual)
        if(n("move")==4&&basic&&n("freeze")==0&&enemy>0&&(!boss||once("prickle")))takeHit(if(boss)1 else 2)
    }
    if(multiplier==4&&enemy==0&&hp>0)heal(3)
    if(dealt>0&&job==1){
        if(n("poison")>0&&n("open")>0&&owns(2))toxin(1)
        if(basic&&proc(1))toxin(3)
        if(awake==1)toxin(when{up->if(basic)1 else 2
            else->(if(basic)1 else 3)+if(once("poisonFirst"))1 else 0})
    }
    put("lastBasic",if(basic)1 else 0)
    if(basic)put("didBasic",1)
    return dealt
}

internal val Tower.manualPreview get():Int {
    val multiplier=if(n("doubleBlock")==0)1 else if(n("boost")==1)4 else 2
    var v=guardAmount*multiplier+n("guardNext")
    when(job){
        0->{
            if(n("critRound")==1&&n("blade")==0)v+=perk(12,6)
            if((awake!=3||!up)&&!(up&&awake==4)&&!used(23))v+=perk(23,3)
        }
        2->if(multiplier>1&&awake==4&&up&&n("turn")==1&&n("doubled")==0)v+=5
        3->{
            if(awake!=2&&!used(5))v+=perk(5,2)
            if(n("didBasic")==1&&n("strikeBlock")==0)v+=perk(8,2)
        }
        4->{
            if(n("leftArmor")==1&&n("guards")==0)v+=perk(3,2)
            if(n("fire")>0&&n("guards")==0)v+=perk(5,2)
            if(!used(16)){
                if(n("plating")>0)v+=perk(16,4)
                else if(n("initialPlate")==0&&n("turn")==1)v+=perk(16,2)
            }
        }
    }
    return adjustGuard(if(resisted(2))(v*.75).roundToInt() else v)
}

private fun Tower.manualBlock(){
    val value=manualPreview
    consumeMark(false)
    put("guardNext",0);put("entangle",0);add("guards",1);add("totalGuards",1)
    when(job){
        0->{
            if(proc(4))ignite(3)
            if(n("critRound")==1)put("blade",1)
            if((awake!=3||!up)&&!(up&&awake==4))proc(23)
        }
        2->{
            if(n("turn")==1){
                put("doubleHit",1)
                if(proc(4))add("hitNext",3)
            }
            if(proc(7))add("plating",1)
        }
        3->{
            if(awake==3&&n("guards")<=2)hurt(3)
            if(awake!=2)proc(5)
            if(n("didBasic")==1)put("strikeBlock",1)
            if(n("struck")==1&&once("activeEclipse"))hurt(perk(15,12))
            if(n("totalGuards")==2&&owns(24))put("scales",min(8,(n("armor")+value)/2))
        }
        4->{
            if(proc(14)){if(n("fire")>0)hurt(2);ignite(3)}
            if(n("plating")>0||n("initialPlate")==0&&n("turn")==1)proc(16)
        }
    }
    gain(value,adjust=false);put("lastBasic",0)
    tell("格挡 +$value")
}

private fun Tower.forgeSkill(){
    add("activatedSkill",1);add("skills",1)
    val first=n("activatedSkill")==1
    val lit=n("fire")>=4
    when(job){
        0->{
            when(awake){
                2->{
                    val damage=burnFormula
                    if(up)put("fire",burnFire)
                    hitEnemy(damage,false);mark(21)
                    put("fire",n("fire")/2)
                }
                3->spellArmor((hitEnemy(drainDamage,false)*if(up).75 else .60).roundToInt())
                else->{spellArmor(parryBlock);put("parry",1)}
            }
            if(lit&&proc(14)){ignite(2);gain(4)}
        }
        1->{
            hitEnemy(cutDamage(first),false)
            val block=cutBlock(first)
            gain(block+if(first)perk(14,if(awake==2)3 else 5) else 0)
            val extend=if(first&&proc(17))1 else 0
            debuff("open",(if(awake==2)1 else 2)+extend)
            if(awake!=2||first)debuff("weak",1+extend)
        }
        2->{put("trick",1);put("boost",1)}
        3->{
            if(awake==2){
                if(proc(1))gain(4)
                when(form){
                    0->{
                        put("form",1)
                        if(proc(4))gain(3)
                        gain(perk(22,9))
                    }
                    1->{
                        put("form",2);gain(stanceBlock+if(proc(5))2 else 0)
                        if(proc(12))debuff("weak",1)
                        if(proc(14))purgeBattle()
                    }
                    else->{
                        put("form",0)
                        if(once("turnReturn"))temporary(if(n("turn")>=5&&owns(21))2 else 1)
                        if(proc(13))gain(5)
                    }
                }
            }else if(n("loaded")==0){
                put("loaded",1)
                if(proc(1))gain(6)
                if(proc(4))gain(2)
                if(n("shots")==1)gain(perk(11,12)+perk(13,5))
            }else{
                put("loaded",0);add("shots",1)
                val stored=n("guardTotal")
                hitEnemy(cannonDamage,false)
                if(awake==3&&up)gain(stored,record=false)
                if(enemy>0&&proc(12))debuff("weak",1)
                if(proc(14))purgeBattle()
                if(awake==1&&enemy>0)freezeTarget()
            }
        }
        4->{
            when(awake){
                2->{gain(if(up)4 else 3);ignite(if(up)3 else 2)}
                3->{
                    hitEnemy(soulDamage,false)
                    val v=min(6-n("built"),if(up&&n("skills")==1)3 else 2)
                    add("built",v);add("plating",v);add("freshPlate",v)
                }
                else->{
                    gain(4)
                    val v=min(if(up)7 else 5,n("armor"))
                    val cap=if(awake==1){if(up)15 else 12}else if(up)10 else 8
                    add("armor",-max(0,v-if(proc(1))2 else 0))
                    val edge=v+(if(awake==1)v/2 else 0)+if(proc(11))4 else 0
                    put("sharp",min(cap,n("sharp")+edge))
                }
            }
            if(proc(7)){add("plating",2);add("freshPlate",2)}
            if(awake in 2..3){
                if(proc(11))add("hitNext",3)
                if(proc(20))put("pierceNext",7)
            }
            if(n("skills")==2&&n("flameTotal")==0&&n("fire")==0&&proc(22))gain(5)
        }
    }
    if(n("skills")==1&&job!=2&&(job==1||job==0&&awake !in 1..3||job==3&&awake!=2||job==4&&awake !in 2..3))say(job+5)
}
internal fun Tower.forgeAction(a:Int){
    if(!allowed(a))return
    if(a==4){resolveRound();return}
    if(a==3||a==5){val before=hp;drink(a==5);flash(true,"饮药 · 生命 +"+(hp-before));return}
    val name=when(a){0->"普攻";1->"格挡";else->actionName}
    val value=enemy
    val shieldBefore=n("shield")
    val firstSegment=n("combo")==0
    val defense=n("armor")
    val loss=hp
    val cost=if(a==2)skillPrice else basicCost(a)
    put("tempAp",max(0,n("tempAp")-cost))
    add("ap",-cost)
    if(a==0)put("freeBasic",0)
    if(a==2&&attackSkill){
        if(intercept)add("shield",6)
        put("strikeSkill",1)
    }
    if(n("firstMove")==0){
        put("firstMove",a+1)
        when(n("move")){
            12->if(a==1)add("shield",4) else add("attack",2)
        }
    }
    when(n("move")){
        13->if(a==1){add("enemyStr",4);add("attack",4)}
        14->if(n("lastBell")==a+1){put("nextLimit",1);put("lastBell",0)}
            else put("lastBell",a+1)
        15->if(a+1==n("forecast"))add("barrage",3)
    }
    put("turnPattern",n("turnPattern") or (1 shl a))
    if(boss&&foeZone==4)add("count"+(a+1),1)
    if(a!=0)put("chain",0)
    if(a!=0)put("lastBasic",0)
    when(a){0->hitEnemy(weapon,true);1->manualBlock();2->forgeSkill()}
    if(hasGear(3,23)&&n("sunlight")<3){
        add("sunlight",1)
        if(n("attack")>0)gain(3) else hurt(5)
    }
    if(n("extraMark")==1&&n("doubleHit")==0){put("doubleHit",1);put("extraMark",0)}
    if(a==0&&canRead)put("chain",if(readBasic)0 else n("chain")+1)
    if(job==3&&n("ap")==0&&proc(6))gain(3)
    val s=buildString{
        append(name)
        if(value!=enemy)append(" · 伤害 "+(value-enemy))
        if(defense!=n("armor"))append(" · 格挡 "+(n("armor")-defense))
        if(a==2&&job==4&&awake !in 2..3)append(" · 锋芒 "+n("sharp"))
    }
    flash(true,s);tell(s)
    if(hp<loss)flash(false,(if(room==0&&kind==4)beastSignals[4] else foeName+" · 还击")+" "+(loss-hp))
    else if(room==0&&kind==2&&shieldBefore>0&&n("shield")==0)flash(false,beastSignals[2])
    else if(room==0&&kind==9&&firstSegment&&n("combo")==1)flash(false,beastSignals[9])
    if(enemy<=0||hp<=0)resolveRound()
}

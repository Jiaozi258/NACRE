package com.asmrhelper.ui.games

import kotlin.random.Random

/** Standalone, deterministic. Forced draft only after defeating floor ten. */
object ForgeSimulation {
    // Only current public state: no RNG sampling, rollback or access to the next room.
    // Test harness only. Score a conservative current-turn plan without
    // advancing the real RNG or reading the next enemy intent. A projection
    // always assumes an ordinary (non-critical) hit.
    private object PlainRoll : Random() {
        override fun nextBits(bitCount:Int)=0
        override fun nextInt(from:Int,until:Int)=until-1
        override fun nextInt(until:Int)=until-1
    }
    private fun Tower.temperPlan():Int {
        val keys=data.keys().asSequence().toList()
        var high=Double.NEGATIVE_INFINITY
        var result=4
        val baseHP=hp
        val baseEnemy=enemy
        val baseEdge=n("sharp")
        val price=when{hp<15->3.3;boss&&n("turn")>=6->1.3;else->2.1}
        val actions=if(n("limited")==1)1 else n("ap")
        // With 3+ actions compare the two-action prefixes, then re-evaluate.
        fun score(one:Int,two:Int){
            val copy=org.json.JSONObject()
            for(key in keys)copy.put(key,data.get(key))
            val trial=Tower(copy,PlainRoll)
            trial.act(one)
            if(two>=0&&trial.phase=="fight"){
                if(!trial.allowed(two))return
                trial.act(two)
            }
            val left=trial.enemy
            val fire=trial.n("fire")
            val kill=left<=fire||trial.n("battle")!=n("battle")
            val incoming=if(kill)0 else trial.forgeThreat
            val cost=baseHP-trial.hp+incoming
            val next=trial.n("sharp")
            val delta=if(kill)baseEnemy else baseEnemy-left
            var score=if(kill)1000.0-cost*price else
                delta+fire+(next-baseEdge)*.88-incoming*price-(baseHP-trial.hp)*price
            if(!kill&&left-fire<=weapon+next)score+=2.5
            if(!kill&&trial.hp<=incoming)score-=1000
            if(!kill&&delta==0&&next<=baseEdge&&fire==0)score-=15
            if(!kill&&one==2&&baseEdge>0)score-=4
            if(score>high){high=score;result=one}
        }
        for(a in 0..2)if(allowed(a)){
            if(actions<=1)score(a,-1) else for(b in 0..2)score(a,b)
        }
        return result
    }
    private fun Tower.tactical(focus:Boolean=true):Int {
        if(stunned)return 4
        val hpRisk=forgeThreat+n("playerPoison")+n("playerFire")+n("hex0")+if(n("root")>0)10 else 0
        val missing=n("max")-hp
        if(allowed(5)&&(missing>=potion(true)||hp<=hpRisk+2&&(!allowed(3)||hp+potion(false)<=hpRisk)))return 5
        if(allowed(3)&&(missing>=potion(false)||hp<=hpRisk+2))return 3
        val atk=allowed(0);val block=allowed(1);val skill=allowed(2)
        if(!atk&&!block&&!skill)return 4
        val ap=n("ap")
        val target=enemy+n("shield")
        val need=forgeThreat
        val power=weapon+n("strength")+n("battleStr")
        val base=if(n("frail")>0)power*3/4 else power
        val hit=base*(if(form==1)2 else 1)*(if(n("doubleHit")==1)if(n("boost")==1)4 else 2 else 1)+n("sharp")+n("hitNext")
        val dot=n("fire")+n("poison")+if(route(1,1)&&up)maxOf(0,n("poison")-1) else 0
        if(dot>=enemy&&n("hex0")<hp)return 4
        if(atk&&hit>=target)return 0
        if(route(0,2)&&skill&&burnFormula>=target)return 2
        // A wolf scales on guards and a root ignores them. Race the timer.
        if(atk&&room==1&&zone<=1){
            if(route(3,2)&&form==0&&skill&&ap>=3)return 2
            if(job==3&&awake!=2&&skill&&(n("loaded")==1||ap==2&&target>2*base))return 2
            if(job==1&&skill&&n("weak")==0&&target>2*base)return 2
            if(job==0&&awake==3&&skill&&need>4)return 2
            if(job==2&&skill&&n("doubleHit")>0)return 2
            if(job==4&&awake==2&&skill&&need>0&&ap>=2&&n("fire")==0)return 2
            return 0
        }
        if(atk&&room==1&&zone==3&&job==4&&n("enemyPlate")>0){
            // Fire bypasses the renewing shield. Finish before the heavy hit.
            if(awake==2&&skill&&ap>0&&base*ap<=target&&n("turn")<6)return 2
            if(awake==3&&skill&&soulDamage+n("strength")>2*base)return 2
            return 0
        }
        if(focus&&route(4,1))return temperPlan()
        if(atk&&basicCost(0)==0&&!(route(3,2)&&form==0&&ap>0)&&!(job==2&&skill&&n("doubleHit")==1))return 0
        if(job==2){
            if(n("turn")==1&&n("firstMove")==0&&block&&n("doubleHit")==0)return 1
            if(skill&&n("doubleHit")==1)return 2
            if(atk&&n("doubleHit")==1)return 0
            if(block&&n("doubleBlock")==1&&need>4&&target>hit*ap)return 1
        }
        if(job==3&&awake==2){
            // Spend the return once. Carry 戈 through a harmless turn or exit
            // before a threatening strike; taking a kill beats changing back.
            if(form==2&&skill&&n("turnReturn")==0)return 2
            if(form==1){
                if(atk&&(target<=hit*ap||need<=2||ap>=2))return 0
                if(skill&&need>0)return 2
            }
            if(form==0&&skill&&ap>=3&&target>base*2)return 2
        }
        if(job==3&&awake!=2&&skill){
            if(n("loaded")==1){
                if(target<=cannonDamage||awake==1&&n("cold")==0&&need>=4||need<=5||n("turn")>5)return 2
            }else if(target>hit*ap&&n("freeze")==0){
                if(ap==1||need<=2)return 2
                if(block&&need>=3)return 1
            }
        }
        if(job==0&&skill){
            if(awake==3&&(need>=3||target<=drainDamage))return 2
            if(awake==2){
                // Do not cash in low stacks. Set up the third basic and time
                // the bonus from 烬王印, or finish before the next enemy action.
                val strike=burnFormula+burnFire/2
                if(strike>=target||strike>=2*base+3&&need<9||strike>=3*base)return 2
            }
            if(awake!=2&&awake!=3&&need>=6&&target>hit*ap&&n("turn")<7&&n("move")!=2)return 2
        }
        if(job==1&&skill){
            if(awake==2&&need>=3&&n("activatedSkill")==0&&ap>=2&&target>hit*ap)return 2
            if(awake==2&&need>3&&n("activatedSkill")==1&&target>hit+dot)return 2
            if(awake!=2&&target>hit*ap+dot&&n("open")==0&&need>=5&&n("turn")<=4)return 2
        }
        if(job==4&&skill){
            // Only spend a second action preparing an edge when a clear
            // break point or a free guard makes up the opportunity cost.
            if(awake !in 2..3&&n("sharp")==0&&ap>=1&&block&&basicCost(1)==0&&n("freeBasic")==0)return 1
            if(awake !in 2..3&&n("sharp")==0&&ap>=2&&need<=4&&owns(12)&&!used(12)&&n("armor")>0)return 2
            if(awake==2&&need>=3&&enemy>hit*ap+dot)return 2
            if(awake==3&&target>hit*ap&&n("built")<6&&need<=5&&n("turn")<=3)return 2
            if(awake !in 2..3&&n("sharp")==0){
                val v=minOf(if(up)7 else 5,n("armor")+4)
                val edge=v+(if(awake==1)v/2 else 0)+if(owns(11)&&!used(11))4 else 0
                val payoff=edge+(if(awake==1)2 else 0)+(if(owns(20)&&!used(20))minOf(7,edge) else 0)
                // Use free guard before tempering. Reserve a point to spend
                // the edge unless preparing during an enemy wind-up.

                if(ap>=2&&payoff>=base&&need<=5&&target>hit*ap)return 2
                if(ap==1&&n("guards")==1&&n("armor")>=need+1&&payoff>=base+2&&edge+base>=target)return 2
                if(ap==1&&need==0&&edge>base&&target>hit)return 2
            }
        }
        if(atk&&target<=hit+base*(ap-1)+dot)return 0
        if(block&&need>=3&&n("guards")==0&&n("turn")<=7&&!shell&&n("freeze")==0)return 1
        return if(atk)0 else 4
    }
    private fun Tower.priority(id:Int):Int {
        val v=item(id)
        val path=awake in 1..3&&id<=24&&v.path==blessing(job,awake).title
        var score=2*v.rarity+if(path)4 else 0
        if(id==31||id==36||id==27||id==35)score+=3
        if(route(0,2)&&id in listOf(4,5,6,13,21))score+=6
        if(route(3,2)&&id in listOf(4,5,13,21,22))score+=5
        if(route(4,1)&&id in listOf(1,11,12,19,20))score+=6
        if(job==4&&id in listOf(4,6,14,21,23,24))score+=9
        if(route(4,1)&&id==20)score+=6
        return score
    }
    private class Audit {
        var battles=0;var burns=0;var burnKills=0;var enter=0;var exit=0;var temper=0;var spend=0
        var gold=0;var spent=0;var visits=0;var buyers=0;var bought=0;var rests=0;var sharp=0;var cleansed=0
        var heals=0;var loot=0;var curses=0;var camps=0;var forging=0
        fun record(t:Tower,a:Int)=with(t){
            if(a==2&&route(0,2))burns++
            if(a==2&&route(3,2)){if(form==0)enter++;if(form==1)exit++}
            if(a==2&&route(4,1))temper++
            if(a==2&&route(4,3))forging++
            if(a==0&&route(4,1)&&n("sharp")>0)spend++
        }
        override fun toString()=listOf(battles,burns,burnKills,enter,exit,temper,spend,gold,spent,visits,buyers,bought,rests,sharp,cleansed,heals,loot,curses,camps,forging).joinToString(",")
    }
    // 0 original policy, 1 basic only, 2 skills first, 3 tactical,
    // 4 tactical with original purchases, 5 only skill after draft,
    // 6 tactical without the tempering planner.
    private fun Tower.bot(mode:Int):Int {
        if(!allowed(0)&&!allowed(1)&&!allowed(2)&&!allowed(3)&&!allowed(5))return 4
        if(mode==3||mode==4)return tactical()
        if(mode==6)return tactical(false)
        if(mode==5){
            if(awake==0)return tactical()
            if(stunned)return 4
            if(allowed(5)&&(hp<=forgeThreat+3||hp<=n("max")-20))return 5
            if(allowed(3)&&(hp<=forgeThreat+3||hp<=n("max")-12))return 3
            return if(allowed(2))2 else 4
        }
        if(stunned)return 4
        if(n("max")-hp>=20||hp<=forgeThreat+4){
            if(allowed(5))return 5
            if(allowed(3))return 3
        }
        val skill=allowed(2)
        if(mode==2&&skill&&!(job==4&&awake !in 2..3&&n("sharp")>0))return 2
        if(allowed(0)&&enemy+n("shield")<=weapon)return 0
        if(mode!=1){
            if(job==2&&skill&&n("doubleHit")>0)return 2
            if(job==4&&awake==1&&skill&&n("sharp")==0&&n("armor")>=5&&n("ap")>=2)return 2
            if(job==3&&awake==2&&skill&&form==0)return 2
            if(job==3&&awake!=2&&skill&&enemy>weapon*2&&
                (n("loaded")==1||n("ap")==1||forgeThreat==0))return 2
            if(job==0&&skill&&((awake==3)||(awake==2&&burnFormula>=weapon*2)||
                (awake !in 2..3&&forgeThreat>=6&&enemy>weapon*2&&n("turn")<6)))return 2
            if(job==1&&skill&&(awake==2||enemy>weapon*2&&n("weak")==0&&forgeThreat>4&&n("turn")==1))return 2
            if(job==4&&skill&&awake==2&&forgeThreat>2&&enemy>weapon)return 2
            if(allowed(1)&&forgeThreat>2&&n("guards")==0&&n("turn")<7&&
                (enemy+n("shield")>weapon*n("ap")||job==2&&n("turn")==1))return 1
            if(job==3&&awake==2&&skill&&form==2)return 2
        }
        return if(allowed(0))0 else 4
    }
    private fun play(j:Int,rank:Int,seed:Int,forced:Int,mode:Int,stats:Audit,noGear:Boolean=false,noCampBuff:Boolean=false):Tower {
        val t=Tower(rng=Random(seed))
        with(t){
            startForge(j,rank,seed%3+1)
            var actions=0
            while(++actions<3000){
                // Diagnostic only. Remove items between actions after drafting.
                // Purchases still cost gold, so this is not an optimal no-shop run.
                if(noGear&&awake>0&&n("order")!=n("erased")){
                    for(id in 1..36)data.remove("item$id")
                    put("erased",n("order"))
                }
                val oldGold=n("gold")
                val oldHex=hexCount
                when(phase){
                    "fight"->{
                        check(n("ap")>=0&&n("tempAp") in 0..n("ap")&&n("bank") in 0..4&&n("turn")<100&&n("weak")<=3&&n("open")<=4&&n("armor")>=0&&n("shield")>=0&&n("ice") in 0..2)
                        val a=bot(mode)
                        check(allowed(a)){"illegal $job $awake $a $floor"}
                        stats.record(this,a)
                        if(a==3||a==5)stats.heals++
                        act(a)
                        if(a==2&&route(0,2)&&phase!="fight"&&hp>0)stats.burnKills++
                    }
                    "route"->choose((0..1).filter{canEnter(step,it)}.maxByOrNull{node(step,it)/10}!!)
                    "awaken"->{if(forced>0){if(n("option1")==forced)put("option1",n("option0"));put("option0",forced)};choose(n("option0"))}
                    "market"->{
                        stats.visits++
                        val before=n("order")
                        if(hp<=n("max")-12&&n("pot")>0){drink(false);stats.heals++}
                        if((mode==3||mode==6)&&n("hex0")>0&&n("gold")>=18)choose(10)
                        if(bagSpace)choose(7)
                        if(mode==3||mode==6){
                            if(job==4&&n("gold")>=40&&(0..4).none{n("slot$it")>0&&priority(n("slot$it"))>=7})choose(8)
                            for(i in (0..5).filter{n("slot$it")>0}.sortedByDescending{priority(n("slot$it"))}){
                                if(i==5&&(n("hexShop")==0||priority(n("slot5"))<6))continue
                                if(n("gold")>=shopPrice(i))choose(i)
                            }
                            if(bagSpace)choose(6)
                        }else{
                            if(bagSpace)choose(6)
                            for(i in intArrayOf(4,1,2,0,3))choose(i)
                        }
                        stats.bought+=n("order")-before
                        if(n("order")>before)stats.buyers++
                        choose(99)
                    }
                    "camp"->{
                        stats.camps++
                        val melt=if(job==4&&!noGear)(1..36).filter{owns(it)&&item(it).rarity<2}.minByOrNull{priority(it)} else null
                        when{
                        (mode==3||mode==6)&&n("hex0")>0&&hp>n("max")/2->choose(10)
                        noCampBuff->{stats.rests++;choose(0)}
                        (mode==3||mode==6)&&melt!=null&&n("permaPlate")<5&&hp>15->choose(100+melt)
                        (mode==3||mode==6)&&hp>n("max")/2&&zone<4->{stats.sharp++;choose(1)}
                        hp<n("max")-6->{stats.rests++;choose(0)}
                        else->{stats.sharp++;choose(1)}
                    }}
                    "event"->{
                        if(mode==3||mode==6){
                            fun pick()=(0..1).firstOrNull{
                                val label=eventLabel(it,false)
                                label.endsWith("获得 10 金")||label.endsWith("8 金增加 4 上限")&&n("gold")>=8||
                                    label.endsWith("6 金恢复 12 血")&&hp<=n("max")-10&&n("gold")>=6||
                                    label.endsWith("清除一层普通诅咒")&&hexCount>0
                            }
                            if(pick()==null&&owns(34)&&n("peek")==0){choose(3);choose(4)}
                            choose(pick()?:2)
                        }else choose(2)
                    }
                    "loot"->{
                        val k=(0..2).filter{n("pick$it")>0}.maxByOrNull{if(mode==3||mode==6)priority(n("pick$it")) else item(n("pick$it")).rarity}
                        choose(if(k==null||n("gold")<relicCost)3 else k)
                    }
                    "victory","lost"->{stats.battles+=n("battle");stats.loot+=(1..36).count{owns(it)};return t}
                    else->error(phase)
                }
                val cash=n("gold")-oldGold
                if(cash>0)stats.gold+=cash else stats.spent-=cash
                stats.curses+=maxOf(0,hexCount-oldHex);stats.cleansed+=maxOf(0,oldHex-hexCount)
            }
            error("stall $phase $floor")
        }
    }
    // Keep the final boss, health, starting resources and RNG identical across
    // loadouts. No shop or healing between samples. A loss scores zero HP.
    private fun probe(j:Int,a:Int,seed:Int,x:Int,y:Int):Int {
        with(Tower(rng=Random(seed))){
            startForge(j,4,3)
            put("floor",50);put("room",2);put("pot",0);put("power",10)
            change("awaken");put("option0",a);pickBlessing(a)
            put("up",1)
            if(x!=0)give(x)
            if(y!=0)give(y)
            forgeFight()
            var steps=0
            while(phase=="fight"){
                check(++steps<150)
                act(tactical())
            }
            return if(phase=="lost")0 else hp
        }
    }
    private fun compareGear(count:Int){
        for(j in 0..4)for(a in 1..4){
            val legal=(1..36).filterNot{j==0&&(it==15&&a<=2||it==14&&a==1)}
            fun run(x:Int,y:Int)=(1..count).sumOf{probe(j,a,90100+it,x,y)}
            val base=run(0,0)
            val single=legal.associateWith{run(it,0)}
            var best=-1;var bestPair="";var synergy=Int.MIN_VALUE;var synergyPair=""
            var samples=0
            for(x in legal)for(y in legal)if(x<y){
                val pair=run(x,y);samples+=count
                val bonus=pair-single.getValue(x)-single.getValue(y)+base
                if(pair>best){best=pair;bestPair="$x+$y"}
                if(bonus>synergy){synergy=bonus;synergyPair="$x+$y"}
            }
            println("$j.$a $base $bestPair $best $synergyPair $synergy "+(samples+(1+legal.size)*count))
        }
    }
    @JvmStatic fun main(args:Array<String>){
        if(args.size>1&&args[1]=="probe"){compareGear(args.first().toInt());return}
        val count=args.first().toInt()
        if(args.getOrNull(1)=="compare"){
            for((j,a,m) in listOf(Triple(1,2,5),Triple(1,2,3),Triple(1,3,3),Triple(1,1,3),
                Triple(3,2,3),Triple(0,3,3),Triple(0,4,3),Triple(2,1,3),Triple(4,1,3),Triple(4,2,3),Triple(4,3,3),Triple(4,4,3))){
                var deaths=IntArray(25)
                val results=(0..3).map{index->
                    (1..count).count{
                        val run=play(j,5,93000+it,a,m,Audit(),index%2==1,index>=2)
                        if(index==0&&run.phase=="lost"&&!run.boss)deaths[if(run.room==1)20+run.zone else run.kind]++
                        run.phase=="victory"
                    }
                }
                println("$j.$a $m "+results.joinToString(" ")+" "+deaths.joinToString(","))
            }
            return
        }
        if(args.getOrNull(1)=="stress"){
            for(j in 0..4)for(a in 1..4){
                val rates=listOf(3,1,2,5).map{policy->
                    (1..count).count{play(j,5,83000+it,a,policy,Audit()).phase=="victory"}
                }
                println("$j.$a "+rates.joinToString(" "))
            }
            return
        }
        if(args.getOrNull(1)=="holdout"){
            for((j,a,m) in listOf(Triple(0,2,3),Triple(0,3,3),Triple(1,2,5),Triple(1,3,1),
                Triple(2,3,1),Triple(3,1,3),Triple(3,2,3),Triple(4,1,3),Triple(4,2,3),Triple(4,3,3))){
                val wins=(0..1).map{idx->
                    (1..count).count{play(j,5,73000+it,a,m,Audit(),idx==1).phase=="victory"}
                }
                println("$j.$a $m "+wins.joinToString(" "))
            }
            return
        }
        for(j in (if(args.size>1)4..4 else 0..4))for(a in 0..4){
            val out=mutableListOf<String>()
            val audit=Audit()
            for((rank,m) in listOf(0 to 3,1 to 3,2 to 3,3 to 3,4 to 3,5 to 3,0 to 1,3 to 1,5 to 1,5 to 2,5 to 0,5 to 4,5 to 5,5 to 6)){
                if(m==6&&(j!=4||a!=1)||m==5&&(a==0||j==2||j==0&&a==1||j==3&&a==2||j==4&&(a==1||a==4))) {out+="NA";continue}
                val stats=if(rank==5&&m==3)audit else Audit()
                var won=0;var total=0;var drafted=0
                repeat(count){
                    val t=play(j,rank,50000+it,a,m,stats)
                    if(t.phase=="victory")won++
                    if(t.awake!=0)drafted++
                    total+=t.floor
                }
                out+="$won/$drafted/"+total/count
            }
            println("$j.$a "+out.joinToString(" ")+" $audit")
        }
    }
}

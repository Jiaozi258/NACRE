package com.asmrhelper.ui.games

import kotlin.math.*

internal val creatures=listOf(
    "钉鼠","矿灯虫","泥壳虫","窃矿客","刺芽","孢子蛙","枯根","吸蜜蝇",
    "钟童","纸偶","修士","残烛","炉渣虫","铆钉兵","煤灰灵","铜盾兵","星砂蚁","暗星体","空壳","陨石灵"
)
internal val tricks=listOf("连咬","蓄光","覆甲","偷金","反刺","毒孢","缠足","吸血","蓄击","分身","祈祷","自燃",
    "灼烧","穿甲","致弱","架盾","连击","充能","模仿","坠星")
internal val eliteHints=listOf("同轮连续出手会激起反扑。","缠足后吸血。","钟声封锁下一轮技能。","散热时会卸去护甲。","沿用上轮首招会被预判。")
internal val bossHints=listOf("重锤穿透一半护甲。","荆棘刺伤攻击者，残血时吸血。","宣判后封锁一轮技能。","炉火会留下灼伤。","预言落下时会抽走魔力。")
internal val Tower.foeZone get()=if(boss && n("secondBoss")==1)3 else zone
internal val Tower.kind get()=zone*4+n("variant")
internal val Tower.foeName get()=when(room){2->bosses[foeZone];1->foes[zone];else->creatures[kind]}
internal val Tower.hint get()=if(boss)bossHints[foeZone] else eliteHints[zone]
internal val Tower.guardValue get():Int {
    val base=6+zone+(if(job==1 && room>0)2 else 0)+bonus(19,2)+(if(n("fire")>0)bonus(58,3) else 0)
    return (base-if(readGuard)4 else 0).coerceAtLeast(1)/(1+n("guards")*2)
}
internal val Tower.readGuard get()=room>0&&n("guardStreak")>=2
internal val Tower.heavy get()=n("move")==1
internal val Tower.threat get():Int {
    if(n("freeze")==1||n("evade")==1)return 0
    val armor=if(n("move")==2&&!has(67))n("armor")/2 else n("armor")
    val flat=n("def")+bonus(63,1)+(if(boss)bonus(61,2) else 0)
    val attack=n("attack")-n("weak")-(if(heavy)bonus(39,3) else 0)-(if(n("ward")>0)3 else 0)
    // Flat defense applies to each bite. Both hits draw from one armor pool.
    val raw=if(n("move")==17)max(0,attack/2-flat)+max(0,attack-attack/2-flat) else attack-flat
    val net=(raw-armor).coerceAtLeast(0)
    return (net*(100+bonus(9,50)+if(n("vulnerable")==1)25 else 0)+50)/100
}
internal val Tower.passiveLoss get()=max(0,n("curse")-bonus(47,2))+n("burn")+n("venom")
internal val Tower.intentName get()=when{
    n("freeze")==1->"冻结"
    n("evade")==1->"闪避"
    else->data.optString("plan")
}

private val fightKeys="turn armor poison fire ice freeze combo hits magic weak evade forced extra control guardStreak venom burn frail vulnerable root silence lastMove firstMove lastSkill guards leeches heals skillUsed shield guardProc credit".split(" ")
internal fun Tower.startEncounter(){
    change("fight")
    for(key in fightKeys)put(key,0)
    put("magic",n("rune"))
    if(room!=0 || rank>=2)put("control",1)
    val life=when(room){
        0->25+zone*6+n("variant")+(step%3)
        1->42+zone*10+step/2+(if(step==8)8 else 0)
        else->80+zone*19
    }
    val full=(life*(if(rank>0)110 else 100)/100) + (level/5)*20
    put("full",full);put("enemy",full-bonus(79,9))
    if(room!=0)put("met$foeZone/$room",1)
    if(room==0)put("seen$kind",1)
    if(n("pact")==3)put(if(rng.nextBoolean())"frail" else "vulnerable",1)
    put("credit",n("loan"));put("loan",0)
    tell(if(boss&&n("secondBoss")==1)"铁门又响了。第二位守门人来了。" else "遭遇 $foeName")
    beginRound()
}

private fun Tower.beginRound() {
    add("turn",1)
    val t=n("turn")
    put("lastMove",n("firstMove"));put("firstMove",0)
    put("lastSkill",n("skillUsed"))
    put("guards",0);put("combo",0);put("skillUsed",0);put("leeches",0)
    put("armor",bonus(74,min(6,n("armor")/2))+bonus(34,2)+bonus(27,min(4,n("curse")*2)))
    var ap=3+(if(has(7))rng.nextInt(-1,2) else 0)+(if(t%5==0)bonus(62,1) else 0)
    if(t==1){ap+=n("speed")+bonus(49,1)+n("credit");put("speed",0)}
    if(t==2)ap-=n("credit")
    put("ap",if(sealedTurn)0 else max(1,ap-n("root")));put("root",0)
    put("magic",min(10,n("magic")+bonus(50,2)+if(job==3)2 else 0))
    add("poison",bonus(56,1));add("ice",bonus(53,1))
    if(n("control")==0 && (n("ice")>=4 || has(2)&&room==0&&t%3==0)) {put("freeze",1);put("ice",0)}
    put("shield",0)
    var hit=5+2*zone+room*2+level/5*4
    var plan="攻击"
    var move=0
    if(room==0)when(kind){
        0,16->{plan=tricks[kind]+" ×2";hit+=2;move=17}
        1,8,17,19->if(t%2==1){plan="蓄力";hit=0}else{plan=tricks[kind];hit+=8;move=1}
        2->{plan="泥壳";put("shield",if(t==1)4 else 2);hit-=2}
        9->{plan="分身 · 首击减半";move=18;hit-=2}
        15->{plan=if(t%2==1)"架盾" else "盾击";put("shield",if(t%2==1)5 else 0);hit-=2}
        3->{plan="偷取 3 金";move=3}
        4->{plan="反刺 1";move=4;hit-=2}
        5->{plan="毒孢";move=5}
        6->{plan="缠足";move=6;hit-=1}
        7->{plan="吸血";move=7}
        10->{plan="祈祷";move=8;hit-=2}
        11->{plan="自燃";hit+=3;move=9}
        12->{plan="灼烧";move=10}
        13->{plan="穿甲";move=2;hit-=3}
        14->{plan="虚弱";move=11}
        18->{plan="复制首招";move=12}
    }
    if(room==1)when(zone){
        0->{plan="连击反扑";move=13}
        1->if(t%2==1){plan="缠足";move=6;hit-=2}else{plan="吸血";move=7}
        2->if(t%2==1){plan="封技";move=14}else{plan="震钟";hit+=3;move=1}
        3->if(t%2==1){plan="铸甲";put("shield",6);hit-=2}else{plan="散热";hit+=4;move=1}
        4->{plan="预判首招";move=15}
    }
    if(boss) {
        if(angry)hit+=2
        if(t%3==0){move=1;plan="重击";hit+=6}
        else if(t%3==2)when(foeZone){
            0->{plan="碎甲";move=2;hit-=2}
            1->{plan=if(angry)"吸血" else "荆棘";move=if(angry)7 else 4}
            2->{plan="宣判";move=14}
            3->{plan="灼烧";move=10}
            4->{plan="噬魔";move=16}
        }
    }
    if(hit>0 && room>0)hit+=1+zone/2
    if(hit>0 && boss)hit+=1
    if(rank>0 && hit>0)hit=(hit*108+99)/100
    if(sealedTurn)hit= min(5,hit)
    put("attack",hit+max(0,t-4)*4);put("move",move);data.put("plan",plan)
}

internal fun Tower.canAct(a:Int):Boolean {
    if(phase!="fight")return false
    if(a==4)return true
    if(sealedTurn)return false
    return when(a){
        0,1 -> n("ap")>0
        2 -> n("ap")>=2 && !has(10) && n("silence")==0
        3 -> n("pot")>0 && hp<n("max")
        else ->false
    }
}

private fun Tower.recover(amount:Int){
    val actual=min(amount,(if(boss)6 else if(room==1 && job==1)5 else 3)-n("heals"))
    if(actual<=0)return
    if(has(4))add("armor",max(0,hp+actual-n("max")))
    add("heals",actual);heal(actual)
}

internal fun Tower.climbAction(a:Int){
    if(!canAct(a))return
    if(a==4){endRound();return}
    if(a==3){
        add("pot",-1);heal(18+bonus(41,6));add("armor",bonus(68,6));tell("喝下药剂。");return
    }
    val first=n("firstMove")==0
    if(first){
        put("firstMove",a+1)
        if(n("move")==15&&n("lastMove")==a+1)add("attack",4)
        if(n("move")==12) {if(a==1)add("shield",4) else add("attack",2)}
    }
    add("ap",if(a==2)-2 else -1)
    if(a==1){
        val block=guardValue
        add("armor",block);add("guards",1)
        val counter=if(n("cold")>0 && n("guardProc")==0){put("guardProc",1);6}else 0
        add("enemy",-counter-bonus(33,if(n("guards")==1)3 else 0))
        tell("护甲 +$block")
    }else strike(a==2)
    settle()
}

private fun Tower.strike(skill:Boolean){
    val sacrifice=bonus(26,2)+if(skill&&job==1)2 else 0
    val paid=min(hp-1,sacrifice)
    add("hp",-paid);add("hits",1);add("combo",1)
    if(n("move")==13&&n("combo")>1)add("attack",2)
    val crit=n("forced")==1 || has(48)&&n("hits")==1 || rng.nextInt(100)<
        6+bonus(15,12)+(if(job==2)min(21,n("combo")*7) else 0)
    put("forced",0)
    var raw=n("power")+rng.nextInt(3)+bonus(20,min(4,n("armor")/3))
    if(n("freeze")>0)raw+=bonus(31,6)
    if(n("combo")==1)raw+=bonus(66,3)
    if(n("hits")%3==0)raw+=bonus(36,4)
    if(hp*2<=n("max"))raw+=bonus(44,4)
    if(paid>=2)raw+=bonus(26,4)
    if(has(65)&&n("combo")==3&&n("turn")==1)add("ap",1)
    if(skill){
        val rested=n("lastSkill")==0&&n("skillUsed")==0
        put("skillUsed",1)
        raw+=n("power")+bonus(37,5)+n("magic")
        put("magic",0);add("ice",bonus(51,2))
        if(has(78))put("weak",min(3,n("weak")+1))
        if(has(71)){raw+=n("fire")*2;put("fire",0)}
        when(job){
            0->{raw+=min(3,n("armor")/2);add("armor",3)}
            1->if(paid>=2){
                raw+=if(rested)9 else 5
                if(rested)add("armor",4)
            }
            2->if(n("control")==0)put("evade",1) else raw+=2
            3->add("ice",if(n("control")==0)4 else 1)
            4->{raw+=2+n("forge");add("armor",if(n("forge")==0)2 else 3)}
        }
    }
    // Critical, opening and relic bonuses share one additive budget.
    var factor=100+bonus(0,28)+bonus(1,min(15,n("gold")/50*3))+bonus(5,min(20,n("curse")*8))+
        (if(!skill)bonus(10,18) else 0)+(if(hp==n("max"))bonus(69,12) else 0)+
        (if(room==1)bonus(60,15) else 0)+bonus(9,24)
    if(crit)factor+=50+bonus(16,25)
    if(n("hits")==1)factor+=bonus(14,32)
    if(has(40)&&rng.nextInt(4)==0)factor+=35
    var damage=raw*min(factor,190)/100
    if(n("frail")>0)damage=damage*3/4
    if(n("move")==18 && n("combo")==1)damage/=2
    val block=min(damage,n("shield"));add("shield",-block);damage-=block
    add("enemy",-damage)
    if(damage>0){
        add("gold",bonus(72,1));add("poison",bonus(21,2)+if(paid>0)bonus(76,2) else 0)
        add("fire",(bonus(22,2)+bonus(54,1))*(1+bonus(29,1)))
        if(has(23)&&n("hits")%3==0)add("ice",2)
        if(n("ice")>=4 && n("control")==0){put("freeze",1);put("ice",0);recover(bonus(52,2))}
        if(n("leeches")==0){
            put("leeches",1)
            recover(min(2,n("leech")+bonus(17,1)+(if(job==1)2 else 0)))
        }
        if(enemy>0&&n("move")==4&&n("freeze")==0)add("hp",-1)
    }
    tell((if(crit)"暴击 · " else "")+"造成 $damage 伤害"+if(paid>0)" · 献祭 $paid" else "")
}

private fun Tower.endRound(){
    if(!sealedTurn && has(8)&&n("turn")==3&&n("extra")==0){
        put("extra",1);put("ap",2);tell("沙漏翻转，行动 +2。");return
    }
    if(n("combo")==0)add("armor",bonus(6,4))
    val poison=n("poison")
    val fire=n("fire")
    val summon=(bonus(25,3)+bonus(77,2)+(if(n("ally")>0)4 else 0))*(1+bonus(43,1))
    val dot=poison+bonus(70,poison/2)+fire+summon+(if(fire>0)bonus(55,3) else 0)+(if(fire*poison>0)4 else 0)
    add("enemy",-dot)
    if(poison>0){recover(bonus(57,1));if(!has(30))add("poison",-1)}
    put("fire",fire/2)
    val frozen=n("freeze")==1
    val dodge=n("evade")==1 || !frozen&&n("control")==0&&rng.nextInt(100)<bonus(24,12)+(if(hp*2<n("max"))bonus(38,10) else 0)
    val damage=if(enemy<=0||dodge)0 else threat
    val loss=damage+passiveLoss
    put("frail",0);put("vulnerable",0);put("silence",0)
    if(n("venom")>0)add("venom",-1)
    put("burn",0)
    if(enemy>0&&!frozen){
        if(dodge){add("enemy",-bonus(32,6));put("forced",bonus(13,1))}
        else {
            if(n("guards")>0&&n("combo")>0&&job==0&&damage==0&&n("attack")>0)add("enemy",-2)
            if(damage>0)add("enemy",-bonus(18,3))
            if(enemy>0)when(n("move")){
                3->if(damage>0)add("gold",-min(3,n("gold")))
                5->if(damage>0)put("venom",2)
                6->if(damage>0)put("root",1)
                7->add("enemy",min(damage,n("full")-enemy))
                8->add("enemy",min(4,n("full")-enemy))
                9->add("enemy",-5)
                10->if(damage>0)put("burn",2)
                11->put("frail",1)
                14->put("silence",1)
                16->put("magic",0)
            }
        }
    }
    add("hp",-loss)
    put("control",if(frozen||dodge)2 else max(0,n("control")-1))
    put("freeze",0);put("evade",0)
    tell((if(sealedTurn)"迟滞 · " else if(frozen)"冻结 · " else if(dodge)"闪避 · " else "")+
        "损失 $loss 生命"+if(dot>0)" · 追加 $dot 伤" else "")
    put("guardStreak",if(n("guards")>0)n("guardStreak")+1 else 0)
    val wave=n("secondBoss")
    settle()
    if(phase=="fight" && wave==n("secondBoss"))beginRound()
}

private fun Tower.settle(){
    if(hp<=0 && has(3)&&n("revived")==0){put("revived",1);put("hp",max(1,n("max")*3/10));tell("烛火重新亮了。")}
    if(hp<=0){change("lost");put("hp",0);tell("Ashe 把你从第 $floor 层背回了镇上。");return}
    if(enemy>0)return
    for(k in listOf("ally","ward","cold"))if(n(k)>0)add(k,-1)
    add("battles",1)
    if(boss && floor==50 && rank==5 && n("secondBoss")==0){
        put("secondBoss",1);startEncounter();return
    }
    if(boss && floor==50){advanceClimb();return}
    var cash=if(room==0)4 else 10
    if(rank>=2)cash=if(room==0)3 else 9
    cash+=bonus(28,5)
    if(n("forfeit")==1){cash=0;put("forfeit",0)}
    add("gold",cash);heal(bonus(35,1));add("max",bonus(75,1))
    val bottle=rng.nextInt(100)<(if(room==0)2 else 0)+bonus(42,6)
    if(bottle)add("pot",1)
    tell("击败 $foeName · +$cash 金"+if(bottle)" · 药剂 +1" else "")
    if(room==0)advanceClimb() else offerRelics()
}

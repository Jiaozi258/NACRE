package com.asmrhelper.ui.games

import kotlin.math.*

private val extraStories="""矿工的假牙|老矿工捂着嘴，指了指当铺。|赎回来|听个漏风的笑话|T-
响石|两块石头正合着你的脉搏响。|揣进衣袋|敲碎取金|MG
无底吊笼|绳子只够放到下一层。|送下矿灯|拉回铁箱|AR
掉漆的路牌|“前方安全”的安字掉了半截。|改成危险|进去看看|CB
园丁的剪刀|剪刀能剪掉影子里打的结。|剪去一截|带上一枝薄荷|XP
酸梅酒|瓶塞一松，整座花园都打了个嗝。|尝一口|卖给花匠|HG
温室租客|一只蜗牛要租你的肩膀。|让它搭车|借它一点盐|AD
萤火标本|玻璃瓶里闪着求救信号。|放飞|换一份种子|ER
走调的钟|钟摆只肯往左。|敲响它|悄悄离开|Q-
错页|书页记着你还没做过的事。|撕下它|改掉结尾|WK
无声唱诗班|领唱递来一颗润喉糖。|加入合唱|含着糖离开|UH
忏悔券|背面小字写着概不退款。|买一张|折成纸鸟|XC
冷炉|药水在炉口冒出细烟。|淬火|盖好瓶盖|I-
断刃回收处|柜台后伸出一只铁手。|定制刀刃|租把盾|SD
哑火|小火苗在风里打哆嗦。|借它一口气|让它钻进灯里|AM
铸币模|模子里还压着半枚旧币。|压一次|捎给铁匠|LT
倒悬的海|水面倒映出地底的天空。|伸手捞星|喝一口海水|RH
流星税|收费员问你有没有许过愿。|补缴|谎称没有|CW
末班彗星|列车长说，站票也算票。|跳上去|托运药箱|EP
天文台的茶|茶杯里转着一颗小月亮。|添茶|取走月亮|UF
借来的明天|明天的你递来一小截时间。|借一刻|不借|N-
迟到的猫|它郑重其事地踩了两脚地图。|摸摸头|目送它离开|Z-
走失的影子|它走在你前面，步子快得多。|雇它探路|借它的靴子|CE
纸船|一艘小船停在水洼里等货。|放入硬币|写封家书|L-
丢失的星座|星图缺了一角，背面透着银光。|拼上去|原样折好|V-""".lines().map{it.split('|')}
internal val stories=tales+extraStories
internal val Tower.market get()=if(has(73))14 else 20
private fun Tower.outcome(i:Int,friend:Boolean):Char {
    val e=n("story")
    return when {
        e>=80->stories[e][4][i]
        e==0->"BK"[i]
        e==36&&friend->"YT"[i]
        e==60->"OF"[i]
        e==69->"JP"[i]
        else->consequence(e,i)
    }
}
private val hints=mapOf(
    'G' to "+12 金",'S' to "12 金换锻造",'D' to "12 金锻甲",'P' to "10 金换药",
    'H' to "6 金回 14 血",'U' to "8 金换 5 上限",'X' to "上限 −5，去普通诅咒",
    'M' to "损 4 血，初始魔力 +2",'W' to "诅咒 +1，攻击 +1",'K' to "暗号 · 下次暗室 +10 金",
    'E' to "损 4 血，下战行动 +1",'A' to "8 金雇同伴两战",'C' to "8 金换两战护符",
    'B' to "遭遇精英",'Q' to "精英战，胜得稀有遗物",'F' to "上限 −10 换遗物",
    'L' to "押 6 金，猜中赢 18 金",'R' to "损 8 血换遗物",'J' to "损 6 血，获得风铃羽",
    'T' to "8 金换本区锻造券",'I' to "消耗一瓶药，下两战首次格挡反伤",
    'N' to "下一战首轮行动 +1，次轮 −1",'Z' to "留下两枚脚印",'Y' to "Ashe 的旧信与齿轮",
    'V' to "放弃下笔战利金，揭示本区奇遇",'O' to "交出最后一件遗物换一件",'-' to "离开"
)
internal fun Tower.roomLabels(friend:Boolean):List<String> {
    val options=when(room){
        3->List(2){i->stories[n("story")][2+i]+" · "+hints.getValue(outcome(i,friend))}
        4->listOf("药剂 · $market 金","选遗物 · ${market+8} 金")
        5->listOf("休息 · 回复 ${16+bonus(45,16)}","锻甲 · 防御 +1")
        6->listOf("取遗物 · 损 6 血","取 16 金")
        8->listOf("磨刀 +1 · 12 金","锻甲 +1 · 12 金")
        else->listOf("探寻遗物 · 损 8 血","承受普通诅咒 · 攻击 +1")
    }
    return options+"离开"
}
internal fun Tower.climbRoom(i:Int,friend:Boolean){
    if(i !in 0..2 || phase!="room")return
    val key=when{
        i==2->'-'
        room==3->outcome(i,friend)
        else->when(room){4->"PR";5->"HD";6->"RG";8->"SD";else->"RW"}[i]
    }
    val cost=when{
        i==2->0
        room==4->market+i*8
        room==5->0
        key in "SD"->12
        key=='P'->10
        key in "HL"->6
        key in "UACT"->8
        else->0
    }
    val blood=when(key){'M','E'->4;'R'->when(room){4->0;6->6;else->8};'J'->6;else->0}
    val error=when{
        n("gold")<cost->"金币不足"
        hp<=blood->"生命不足"
        key in "SD" && (n("smith")>0||n("forge")>=3)->"锻造额度已用完"
        key=='X'&&(n("curse")==0||n("max")<=5)->"没有可净化的普通诅咒"
        key=='F'&&n("max")<=10->"生命上限不足"
        key=='O'&&relics.indices.none(::has)->"没有可交换的遗物"
        key=='I'&&n("pot")==0->"没有药剂"
        else->null
    }
    if(error!=null){tell(error);return}
    add("gold",-cost);add("hp",-blood)
    tell(if(key=='-')"轻轻带上了门。" else if(room==3)hints.getValue(key) else roomLabels(friend)[i])
    if(room==9&&i!=2){add("gold",bonus(46,12)+10*n("echo"));put("echo",0)}
    when(key){
        'S','D'->enhance(key=='S')
        'G'->add("gold",if(room==6)16 else 12)
        'P'->add("pot",1)
        'H'->heal(if(room==5)16+bonus(45,16) else 14)
        'U'->{add("max",5);heal(5)}
        'X'->{add("max",-5);heal(0);add("curse",-1)}
        'M'->add("rune",2)
        'W'->{add("curse",1);add("power",1)}
        'K'->{put("echo",1);put("heard",1)}
        'E'->put("speed",1)
        'A'->put("ally",2)
        'C'->put("ward",2)
        'I'->{add("pot",-1);put("cold",2)}
        'B','Q'->{put("room",1);put("rare",if(key=='Q')1 else 0);startEncounter();return}
        'F','O','R'->{
            if(key=='F'){add("max",-10);heal(0)}
            if(key=='O')drop(relics.indices.last(::has))
            offerRelics();return
        }
        'L'->if(rng.nextBoolean()){add("gold",18);tell("赢了 18 金。")}else tell("硬币落进了缝里。")
        'N'->put("loan",1)
        'T'->put("coupon",1)
        'V'->{put("preview",1);put("forfeit",1)}
        'Z'->put("cat",1)
        'J'->grant(79)
        'Y'->{grant(11);put("letter",1)}
    }
    advanceClimb()
}

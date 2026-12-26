package com.asmrhelper.ui.games

import android.content.SharedPreferences
import java.time.LocalDateTime

internal data class Speech(val text:String,val mood:String="normal",val asking:Boolean=false)

internal fun salutation(now:LocalDateTime):String = when(now.monthValue*100+now.dayOfMonth){
    101 -> "新年好！"
    601 -> "儿童节快乐！"
    1001 -> "国庆快乐！"
    1031 -> "万圣节快乐！"
    1224 -> "平安夜快乐！"
    1225 -> "圣诞快乐！"
    else -> when(now.hour){
        in 5..10 -> "早上好！"
        in 11..13 -> "中午好！"
        in 14..17 -> "下午好！"
        in 18..22 -> "晚上好！"
        else -> "还没睡呀？"
    }
}

private val afterGame=listOf(
    "刚才那盘棋，我还在锅盖上比划呢。来，喝口茶，陪我复个盘？",
    "刚才下到一半，我其实有点紧张。你看，手心的棋子都捏热了。",
    "容我把刚才那盘棋记下来。过些日子再看，兴许咱们俩都会吃一惊。",
    "排完雷了？很好。下一项任务，找个地方把这双腿晾一晾。",
    "",
    "你刚走我就开了一把……没忍住。那两个大数隔着一格，太折磨人了。",
    "从塔里回来就好。手伸出来，看看虎口磨破了没。",
    "刚才那一局，有只小恶魔紧张得把尾巴打成了结。好吧，是我。",
    "刚收下来的先放仓库。你要是肯分点给怡，她准给你留饭。"
)
internal val rewardNames=listOf("金线漆棋与进度条伙伴","竹林棋盘","海蓝藏书棋","行军图","向导","CRT 街机","铸魂者","月牙轮盘与进度条伙伴","珍珠花")
private val gifts=listOf(
    "开这只匣子看看。金线是我一笔笔描的！以后听歌也能叫我去进度条上坐坐。",
    "竹子是我画的。近看有点歪……这块棋盘，送你。",
    "海蓝藏书棋装订好了。翻开扉页，那里写着我最好的棋友的名字。",
    "这张行军图我都快背下来了。给，带它去扫雷吧。",
    "",
    "给你留了台老显像管机子。下回合数字用这个，别嫌颜色绿啊。",
    "来，把铁钳拿稳。我教你铸魂。下回进塔，就用我的手艺。",
    "月牙轮盘今晚归你啦！再送你一只会坐在进度条上的恶魔。对，就我。",
    "这些珍珠花种子我攒了好些年。等农场升到六级，给它挑块朝阳的地。"
)
private val deliveries=listOf("番茄在锅里呢，尝口汤再走？","怡姐吃了三块瓜。她还说自己不馋。","托你的福，茶会满座。","土豆烤得裂了皮，香得很。","","咖啡收到了。没喝完，真的。","好辣……水！","草莓都洗好了。你先挑最大的！","萝卜送到了，小两口说改天来帮忙。")
private val away=listOf("你常坐那把椅子我又垫高了一点。坐坐看。","好久不见。我长高了。","这段时间我替你留了几期报纸。","回来就好，码头的风没把咱俩吹散。","欢迎回来。","……原来没把我删了啊。","还认得回炉子的路啊。","失踪人口！……下回走之前说一声嘛。","你不在这几天，瓜秧都过墙了。")
private val questions=listOf(
    "新招牌写什么好？|回来就有饭|就写个怡字|好！少写个字都不像我。|行，省下来的漆够给秋画辆车。|昨天你挑的那句话，我给描在门楣上了。|一大早秋就在门口练写我的名字。",
    "要是开棋馆，你肯来吗？|明天就去看地|我给你当伙计|好，桥头见。记得来。|工钱……我得先攒攒。|你真来了。我带了把尺子。|怡姐说我得先学会给你发工钱。",
    "我写了篇推理故事，愿意猜猜凶手吗？|那只鹅|借书的人|请问我哪儿露馅了？|很合理。看来得把借书人的证词改一改。|我给鹅加了段不在场证明。|借书人已经有了新证词，劳你再读一遍。",
    "明早钓鱼，来不来？|明天码头见|我负责吃鱼|那我多带把竿。|成，我还得负责给你挑刺呗？|给你留的那根竿最好使。|得，鱼倒没钓着，给你烤了土豆。",
    "",
    "二号手柄又漂移了。要扔吗？|一起修|留着拆零件|那你明天带把小螺丝刀。|也行，我舍不得那个蓝键。|修好了……先别夸，试试左边。|拆下来的蓝键，我给你做了枚别针。",
    "骑士团的旗用什么图案？|两把剑|一朵花|你一把，我一把。|少见。倒也没人规定骑士不能爱花。|那两把剑我绣反了……别笑。|花绣好了，用的是炉火的颜色。",
    "你觉得恶魔也能成为好人吗？|你已经是了|先还人家手柄|……不许看，我脸红了。|你怎么知道是我！|昨天那句话，我睡前偷偷又念了两遍。|手柄还啦。趁他没看见。",
    "退休以后，我该干点儿啥？|种一坡花|去海钓|得，还是没离开锄头。|我得去缠着 Arthur 学两招。|我把坡上的石头都捡了。咱俩一起播种？|Arthur 给我讲了半天怎么挂饵，没讲怎么钓。"
)
private val prank=listOf(
    5 to "有人把我街机最高分的名字改成了「笨蛋」。你去剧场看看，那家伙肯定在偷笑。",
    7 to "什么街机？什么笨蛋？……他发现得这么快？别说是我啊。",
    5 to "果然是她。我把剧场开场铃换成了起床铃。你可别坐前排。",
    7 to "你知道台下有几个人听到铃声就站起来了吗？六个！我宣布这场戏大获成功。"
)
internal fun answer(p:SharedPreferences,id:Int,choice:Int,now:LocalDateTime):Speech {
    val q=questions[id].split('|')
    if(p.contains("reply$id"))return Speech(q[p.getInt("reply$id",0)+3])
    p.edit().putInt("reply$id",choice).putInt("promise$id",now.toLocalDate().toEpochDay().toInt())
        .putInt("bond$id",bondAfter(p.getInt("bond$id",0))).apply()
    return Speech(q[choice+3],"happy")
}
internal fun replies(id:Int)=questions[id].split('|').drop(1).take(2)
internal fun talk(p:SharedPreferences,id:Int,now:LocalDateTime,first:Boolean):Speech {
    val date=now.toLocalDate()
    val day=date.toEpochDay().toInt()
    val old=p.getInt("seen$id",0)
    val newDay=first&&day>old
    val bond=p.getInt("bond$id",0).coerceIn(0,60)
    val e=p.edit()
    if(newDay){
        e.putInt("seen$id",day)
        if(id!=4)e.putInt("bond$id",bondAfter(bond,1))
        val streak=if(day-old==1)p.getInt("visits$id",0)+1 else 1
        e.putInt("visits$id",streak)
        if(id==1 && streak>=7 && !p.getBoolean("boat",false))e.putBoolean("boat",true).putBoolean("paper",true)
    }
    e.apply()
    val tone=p.getInt("tone",1).coerceIn(0,2)
    if(id==4){
        val n=p.getInt("bot$tone",0)
        p.edit().putInt("bot$tone",(n+1)%50).apply()
        if(newDay&&now.hour<5)return Speech(listOf("已过午夜。休息建议仅供参考。","还没睡吗？需要我带路吗？","还没睡呀……我把提示音关小，陪你一会儿。")[tone],if(tone==2)"happy" else "normal")
        return Speech(botLines[tone][n],if(tone==2)"happy" else "normal")
    }
    fun once(key:String,text:String,mood:String="happy"):Speech {
        p.edit().remove(key).apply()
        return Speech(text,mood)
    }
    if(bond==60&&!p.getBoolean("gift$id",false)){
        p.edit().putBoolean("gift$id",true).apply()
        return Speech(gifts[id],"happy")
    }
    if(id==1&&p.getBoolean("paper",false))return once("paper","你连着来了七天。我折了条船，放在桥下啦。你看！")
    if(p.getBoolean("delivery$id",false))return once("delivery$id",deliveries[id])
    if(p.getBoolean("played$id",false)){
        val record=p.getBoolean("record$id",false)
        val streak=p.getInt("streak$id",0)
        val score=p.getInt("best$id",0)
        return once("played$id",when{
            record && id==5 -> "$score 分？……别走，我要把这个分数留在开机画面上。"
            record && id==3 -> "$score 颗，整片雷区都清干净了。今天你来当教官。"
            record && id==6 -> "已经到第 $score 层了？剑拿来，我帮你检查一下刃口。"
            streak<=-2 -> listOf("缓口气再下，别急着翻盘。","要不……我让你两颗？","连续几盘都很接近，愿意复盘吗？","歇一会儿，别跟地雷赌气。","","又卡住了？换个角试试。","别光想着冲，先看它的手。","我发誓没偷换道具。再来？","")[id]
            streak>=2&&id!=8 -> listOf("你这是奔着砸我招牌来的呀！","你连赢了……教教我？","看来得换开局了。","我都快退休了，你来接班？","","……我不该教你那招的。","再来一趟，看看你的极限。","再赢我就要长出第三只角了！","")[id]
            else->afterGame[id]
        },if(streak<0)"sad" else "happy")
    }
    val promised=p.getInt("promise$id",0)
    if(promised in 1 until day) {
        val missed=id in listOf(1,3,5)&&p.getInt("reply$id",0)==0&&day>promised+1
        return once("promise$id",if(missed)listOf("","那天没等到你。尺子我还留着，下次吧。","","没来呀？鱼也爽了约，扯平。","","螺丝刀我自己找到了。下回早点来。")[id] else questions[id].split('|')[5+p.getInt("reply$id",0)],if(missed)"sad" else "happy")
    }
    if(newDay&&old>0&&day-old>6)return Speech(away[id],"happy")
    val scene=p.getInt("prank",0)
    if(prank.getOrNull(scene)?.first==id && bond>=4){
        p.edit().putInt("prank",scene+1).apply()
        return Speech(prank[scene].second,"happy")
    }
    if(bond>=12&&!p.contains("reply$id")&&p.getInt("asked$id",0)!=day){
        p.edit().putInt("asked$id",day).apply()
        return Speech(questions[id].substringBefore('|'),"normal",true)
    }
    return dailySpeech(p,id,now,bond,newDay)
}

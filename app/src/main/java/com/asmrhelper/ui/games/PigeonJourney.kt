package com.asmrhelper.ui.games

import com.asmrhelper.ui.games.Cargo.*
import com.asmrhelper.ui.games.Talent.*
import java.util.Random
import java.util.Collections

internal enum class Flight { FORK, SITE, PICK, BOSS, LETTER, END }
internal enum class Bird(val title: String, val skill: String) {
    POST("邮差 · 阿迟","6 肉 4 羽，带铜钥匙。每章第一次飞离免费。"),
    COOK("灶鸽 · 饭勺","8 肉 2 羽，带面包。每次吃东西额外回 1 肉。")
}

internal data class Run(
    val seed: Long, val bird: Bird, val daily: Boolean = false,
    val chapter: Int = 0, val stop: Int = 0, val phase: Flight = Flight.FORK, val side: Int = 0,
    val meat: Int = if (bird == Bird.POST) 6 else 8, val feather: Int = if (bird == Bird.POST) 4 else 2,
    val chase: Int = 0, val armor: Int = 0, val flock: Int = 0, val lies: Int = 0,
    val beak: Cargo? = if (bird == Bird.POST) KEY else LOAF, val belly: List<Cargo> = emptyList(),
    val talents: Set<Talent> = emptySet(), val rat: Boolean = false, val rescued: Boolean = false,
    val flew: Boolean = false, val echo: Cargo? = null, val scouted: Boolean = false,
    val hp: Int = 0, val round: Int = 0, val step: Int = 0,
    val ending: String = "", val log: List<String> = emptyList(), val mailed: Cargo? = null
) {
    val cap get() = if (HEAVY in talents) 12 else 8
    fun has(item: Cargo) = beak == item || item in belly
    fun spend(item: Cargo): Run {
        require(has(item))
        val result = if (beak == item) copy(beak = null) else copy(belly = belly - item)
        return if (item == COIN && LUCK in talents) result.gain(shield=2) else result
    }
    fun gain(food:Int=0, wings:Int=0, heat:Int=0, shield:Int=0, friends:Int=0) =
        copy(meat=(meat+food).coerceIn(0,cap), feather=(feather+wings).coerceIn(0,6),
            chase=(chase+heat).coerceIn(0,6), armor=(armor+shield).coerceIn(0,6),
            flock=(flock+friends).coerceIn(0,3))
    fun hit(n: Int) = gain(food=-(n-armor).coerceAtLeast(0),shield=-n)
    fun note(msg:String) = copy(log=(log+msg).takeLast(32))
    fun finish(reason:String) = copy(phase=Flight.END,ending=reason).note(reason)
}

internal data class Move(val title:String, val cost:String, val apply:(Run)->Run)
internal data class Page(val title:String, val body:String, val moves:List<Move>)

internal class Journey(val r:Run) {
    private val cycle = r.chapter/3
    // Mix adjacent daily seeds before the first small bounded draw.
    private fun dice(salt:Int, group:Int = r.chapter):Random {
        val input = r.seed + group.toLong()*104729L + salt*1000000007L
        return Random(java.util.SplittableRandom(input).nextLong())
    }
    private fun <T> deck(items:List<T>, salt:Int, group:Int = r.chapter) =
        items.toMutableList().also { Collections.shuffle(it,dice(salt,group)) }
    val districtIndex = deck(listOf(0,1,2,3),1,cycle)[r.chapter%3]
    val district = districts[districtIndex]
    val chief = district.chiefs[dice(2).nextInt(2)]
    val sites = deck(district.sites,3)
    private val weather = dice(4).nextInt(4)
    private val laws = deck(listOf(0,1,2,3,4),5,0).take((cycle+1).coerceAtMost(5))
    private val hazard = dice(10+r.stop*2+r.side).nextInt(4)
    private val rest get() = r.stop == 2
    private val food get() = if (r.bird == Bird.COOK) 1 else 0
    private val danger get() = if (r.chase >= 5 && !rest) 1 else 0
    private val free get() = r.bird == Bird.POST && !r.flew
    private val flightCost get() = if (free) 0 else (2 + (if(weather==1)1 else 0) +
        (if(r.meat>=7)1 else 0) - (if(districtIndex==0)1 else 0) -
        (if(TECH in r.talents && r.has(CHIP))1 else 0)).coerceAtLeast(1)
    val rules get() = listOf("晴 · 视野清晰","逆风 · 飞离多耗 1 羽","细雨 · 休息多回 1 肉","夜雾 · 搜刮少加 1 追捕")[weather] +
        "  /  " + laws.joinToString(" · ") { listOf("假币禁止流通","说谎长 1 羽","休息多长 1 羽","分食获 1 护甲","首领首击加 1")[it] }
    private val coinOK get() = 0 !in laws || LUCK in r.talents
    val page: Page by lazy {
        when (r.phase) {
            Flight.FORK -> fork()
            Flight.SITE -> event()
            Flight.PICK -> pick()
            Flight.BOSS -> boss()
            Flight.LETTER -> letter()
            Flight.END -> Page(r.ending, "第 ${r.chapter+1} 章 · 共行动 ${r.step} 次",emptyList())
        }
    }
    fun act(i:Int):Run {
        val action = page.moves[i]
        val next = action.apply(r)
        val delta = listOf("肉" to next.meat-r.meat,"羽" to next.feather-r.feather,
            "追捕" to next.chase-r.chase,"甲" to next.armor-r.armor,"伴" to next.flock-r.flock)
            .filter { it.second!=0 }.joinToString(" ") { (k,v) -> k + (if(v>0)"+" else "") + v }
        val result = next.copy(step=r.step+1).note(action.title+"  "+delta)
        return if (result.meat==0 && result.phase!=Flight.END) result.finish("止步于"+page.title) else result
    }
    private fun fork():Page {
        val list = buildList {
            for (side in 0..1) {
                val site = sites[r.stop*2+side]
                val known = if (r.scouted) " · 借助${site.tool.title}可避开追捕" else ""
                add(Move(site.title, "可得${site.reward.title} · 追捕 +${toll(site,side)}"+known) {
                    it.copy(side=side,phase=Flight.SITE)
                })
            }
            if (!r.scouted && r.feather>0) add(Move("侦察两条路","消耗 1 羽，探明捷径并减少 1 追捕") {
                it.gain(wings=-1,heat=-1).copy(scouted=true)
            })
        }
        val intro = if (r.chapter==0 && r.stop==0)
            "烤鸽店托你送一封加急信。收件人是你。背面写着「签收后，请连鸽带信放入烤盘」。\n\n" else ""
        return Page(if(rest)"补给站 · 选一条街休息" else "岔路 · 第 ${r.stop+1} 站",
            intro+district.rule+"\n"+rules,list)
    }
    private fun toll(s:Site, side:Int) = (s.toll + (if(districtIndex==1)1 else 0) -
        (if(districtIndex==2 && side==1)1 else 0) - (if(weather==3)1 else 0) +
        (if(dice(10+r.stop*2+side).nextInt(4)==1)1 else 0)).coerceAtLeast(0)

    private fun advance(state:Run):Run {
        if (state.meat==0) return state
        var next = state
        if (districtIndex==3 && r.stop%2==1 && r.echo!=null && !state.has(WATCH)) {
            next = if (state.beak==null) state.copy(beak=r.echo).note("回声送回了${r.echo.title}")
                else state.gain(wings=1).note("回声化为 1 羽")
        }
        val stop = r.stop+1
        val phase = when(stop) {
            2,4 -> Flight.PICK
            5 -> Flight.BOSS
            else -> Flight.FORK
        }
        val hp = if (phase==Flight.BOSS) 8 + 2*r.chapter.coerceAtMost(7) + (if(next.chase==6)2 else 0) else 0
        return next.copy(stop=stop,phase=phase,scouted=false,hp=hp,round=0)
    }

    private fun event():Page {
        val site = sites[r.stop*2+r.side]
        val price = toll(site,r.side)
        val list = mutableListOf<Move>()
        val extra = if (districtIndex==1 && site.reward in listOf(LOAF,MUSHROOM)) 1 else 0
        val hunter = if (danger>0) " · 猎手伤害 1" else ""
        fun collect(state:Run, heat:Int, safe:Boolean=false):Run {
            var result = state.gain(food=extra,heat=heat).copy(beak=site.reward,echo=site.reward)
            if (site.title=="欠租的鼠洞") result=result.copy(rat=true).note("老鼠答应在市场帮你。")
            if (site.title=="猫与铁笼") result=result.copy(rescued=true).gain(heat=-2,friends=1).note("信鸽带路，追捕 −2，跟班 +1。")
            if (hazard==2) result=result.gain(shield=1)
            if (hazard==3) result=result.gain(wings=1)
            return advance(if (safe) result else result.hit(danger))
        }
        val replace = r.beak?.let { "替换${it.title} · " }.orEmpty()
        list += Move(site.action, replace+"得到${site.reward.title} · 追捕 +$price"+hunter) { collect(it,price) }
        if (r.has(site.tool) && (site.tool!=COIN || coinOK)) {
            val loss = if (r.beak == site.tool) "" else replace
            list += Move(site.trick, "用掉${site.tool.title} · ${loss}得${site.reward.title} · 追捕 −1") {
                collect(it.spend(site.tool),-1,safe=true)
            }
        }
        if (site.title=="猫与铁笼" && (r.rat || r.has(KEY))) {
            list += Move(if(r.rat)"派老鼠钻进铁笼" else "用钥匙救鸽","跟班 +1 · 追捕 −3") {
                advance((if (it.rat) it else it.spend(KEY)).copy(rescued=true).gain(friends=1,heat=-3))
            }
        }
        if (site.title=="鸽舍修理铺" && r.belly.size==2)
            list += Move("拼装假翅膀","消耗胃中两件物品 · 得剪风客和 4 羽") {
                advance(it.copy(belly=emptyList(),talents=it.talents+WING).gain(wings=4))
            }
        if (r.beak==null) {
            val penalty = if (BLUFF in r.talents) 0 else 1
            list += Move("谎称自己是店长","追捕 +$penalty · 每三次得印章"+hunter) {
                val stamp = it.lies==2
                advance(it.copy(lies=(it.lies+1)%3,beak=if(stamp)INK else null)
                    .gain(wings=if(1 in laws)1 else 0,heat=penalty,shield=1).hit(danger))
            }
        }
        if (rest && r.meat>2 && r.armor<=3) list+=Move("黑市换甲","消耗 2 肉 · 甲 +3 · 追捕 −2") {
            advance(it.gain(food=-2,shield=3,heat=-2))
        }
        if (r.feather>=flightCost) list+=Move("振翅飞离","消耗 $flightCost 羽 · 追捕 −3") {
            advance(it.copy(flew=true).gain(wings=-flightCost,heat=-3))
        }
        if (rest) {
            val heal = if(weather==2)4 else 3
            val wing = if(2 in laws)3 else 2
            list+=Move("收起翅膀休整","肉 +$heal · 羽 +$wing · 追捕 −1") {
                advance(it.gain(food=heal,wings=wing,heat=-1))
            }
        } else list+=Move("沿墙绕路","羽 +1 · 追捕 +1"+hunter) { advance(it.gain(wings=1,heat=1).hit(danger)) }
        val local = listOf("巷子空空荡荡。","巡逻加密，搜刮多加 1 追捕。","拾取时多得 1 护甲。","拾取时多得 1 羽。")[hazard]
        return Page(site.title,site.story+"\n"+local+if(danger>0)" 猎手已追到。" else "",list)
    }

    fun inventory():List<Move> = buildList {
        if(r.phase !in listOf(Flight.SITE,Flight.FORK,Flight.BOSS)) return@buildList
        r.beak?.let { item ->
            if (item==LOAF || item==MUSHROOM) {
                val mushroom = item==MUSHROOM
                val heal = (if(mushroom)3 else 2) + food + if(HERB in r.talents)1 else 0
                val feathers = if(HERB in r.talents)1 else 0
                add(Move("吃掉"+item.title,if(mushroom)"肉 +$heal 或羽 +3" else "肉 +$heal") {
                    val eat = !mushroom || dice(48+r.stop).nextBoolean()
                    it.spend(item).gain(food=if(eat)heal else 0,wings=feathers+if(eat)0 else 3)
                })
                if (!mushroom && r.flock<3) add(Move("分面包","跟班 +${if(FLOCK in r.talents)2 else 1}") {
                    it.spend(item).gain(friends=if(FLOCK in it.talents)2 else 1,shield=if(3 in laws)1 else 0)
                })
            } else if (r.belly.size<2) add(Move("吞下"+item.title,"占用 1 胃格"+if(item==BOLT)" · 甲 +2" else "") {
                it.copy(beak=null,belly=it.belly+item).gain(shield=if(item==BOLT)2 else 0)
            })
            add(Move("丢弃"+item.title,if(GHOST in r.talents)"追捕 −2" else "腾出嘴") {
                it.copy(beak=null).gain(heat=if(GHOST in it.talents)-2 else 0)
            })
        }
        r.belly.forEachIndexed { i, item ->
            add(Move("吐掉"+item.title,"丢弃胃中第 ${i+1} 件物品") {
                it.copy(belly=it.belly.filterIndexed { j,_ -> j!=i })
            })
        }
    }
    private fun pick():Page {
        val choices = deck(Talent.entries.filterNot { it in r.talents },60+r.stop).take(3)
        val moves = choices.map { t -> Move(t.title,t.rule) { it.copy(talents=it.talents+t,phase=Flight.FORK) } }
        return Page("换羽 · 选择变异","本轮内可以混搭。已获得的变异不会重复抽到。",
            moves + Move("休养","肉 +2 · 甲 +1") { it.gain(food=2,shield=1).copy(phase=Flight.FORK) })
    }
    private fun boss():Page {
        val intent = (r.round+dice(80).nextInt(3))%3
        val magnet = chief.title=="吞币闸机" && r.has(MAGNET)
        val damage = (1+intent+(if (r.chapter>=1) 1 else 0)+(if(r.round==0 && 4 in laws)1 else 0)+(if(magnet)1 else 0)
            -(if(CLOCK in r.talents && r.round%2==1)1 else 0)).coerceAtLeast(0)
        fun strike(state:Run, power:Int, block:Int=0):Run {
            val left = (r.hp-power).coerceAtLeast(0)
            val after = state.copy(hp=left,round=r.round+1)
            if (left==0) {
                val fed = after.gain(food=2,wings=2,heat=-6,friends=-1)
                    .note("击败${chief.title}。肉 +2，羽 +2，追捕清零。"+if(after.flock>0)"一名跟班回巢。" else "")
                return if ((r.chapter+1)%3==0) fed.copy(phase=Flight.LETTER)
                    else fed.nextChapter()
            }
            val loss = (damage-block).coerceAtLeast(0)
            return after.hit(loss).note("${chief.title}使出「${chief.plans[intent]}」，来袭伤害 $loss。")
        }
        val punch = 2 + (if(IRON in r.talents) r.belly.size else 0) +
            (if(FLOCK in r.talents)r.flock else 0) + (if(HEAVY in r.talents && r.meat>=7)2 else 0)
        val jump = 3 + (if(TECH in r.talents && r.has(CHIP))2 else 0) + (if(WING in r.talents)1 else 0)
        val spend = if (r.round==0 && WING in r.talents) 0 else 2
        val moves = buildList {
            add(Move("啄击","伤害 $punch · 羽 +1") { strike(it.gain(wings=1),punch) })
            if (r.feather>=spend) add(Move("飞扑","消耗 $spend 羽 · 伤害 $jump · 格挡 2") {
                strike(it.gain(wings=-spend),jump,2)
            })
            if (r.has(chief.weak) && (chief.weak!=COIN || coinOK))
                add(Move("利用弱点 · "+chief.weak.title,"消耗道具 · 伤害 6 · 免伤") {
                    strike(it.spend(chief.weak),6,damage)
                })
            if (r.beak==null && BLUFF in r.talents && r.round%2==0)
                add(Move("谎报工伤","伤害 2 · 本回合免伤") { strike(it,2,damage) })
            if (r.flock>0) add(Move("叫来跟班","送走 1 名跟班 · 伤害 3 · 免伤") {
                strike(it.gain(friends=-1),3,damage)
            })
            if (r.has(COIN) && coinOK && chief.weak!=COIN)
                add(Move("贿赂","花 1 硬币 · 伤害 3 · 免伤") { strike(it.spend(COIN),3,damage) })
            if (r.has(KEY)) add(Move("钥匙突刺","消耗钥匙 · 伤害 4 · 格挡 1") { strike(it.spend(KEY),4,1) })
        }
        return Page(chief.title+"  ·  耐力 "+r.hp,
            "第 ${r.round+1} 回合，你先行动。对方将${chief.plans[intent]}，造成 $damage 伤害。击败对方可打断。\n弱点 · ${chief.weak.title}"+
            (if(magnet)"  磁铁吸附，来袭 +1" else "")+(if(!coinOK)"  本轮硬币无效" else ""),moves)
    }

    private fun Run.nextChapter() = copy(chapter=chapter+1,stop=0,phase=Flight.FORK,round=0,
        hp=0,side=0,flew=false,echo=null,scouted=false)

    private fun letter():Page = Page("信封背面 · 第 ${cycle+1} 夜",
        "收件人那一栏还是空的。你可以结束旅程，或选一项变异带去下一夜。嘴里的物品将寄回巢中。",buildList {
            add(Move("把信送进空烤箱","结局 · 准点下班") { it.finish("准点下班") })
            add(Move("拆开信封","结局 · 逃离餐桌") { it.finish("逃离餐桌") })
            if (r.has(INK) || r.lies>=2) add(Move("改写收件人","结局 · 店主签收") { it.finish("店主签收") })
            if (r.rescued || r.flock>0) add(Move("联合鸽群买下店铺","结局 · 深夜面包房") { it.finish("深夜面包房") })
            val carry:List<Talent?> = r.talents.toList().ifEmpty { listOf(null) }
            carry.forEach { t ->
                add(Move("继续飞 · "+(t?.title?:"轻装"),"无尽模式 · 仅保留此变异，肉和羽补满") {
                    it.nextChapter().copy(talents=listOfNotNull(t).toSet(),meat=if(t==HEAVY)12 else 8,
                        feather=6,mailed=it.beak?:it.mailed,beak=null)
                })
            }
        })
}

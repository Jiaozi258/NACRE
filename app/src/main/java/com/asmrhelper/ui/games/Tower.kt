package com.asmrhelper.ui.games

import kotlin.math.*
import kotlin.random.Random
import org.json.JSONObject

internal val regions=listOf("遗忘矿井","腐烂庭院","沉默教堂","熔火王城","星蚀之巅")
internal val bosses=listOf("无首矿工","荆棘新娘","失声主教","铸铁君王","无名观星者")
internal val foes=listOf("岩晶狼","捕食藤","守夜魂","熔炉卫士","星辉蛾")
internal val jobs=listOf("流浪骑士","血契猎人","游荡盗贼","星术师","铸魂者")
internal val jobInfo=listOf("格挡反击，技能盾击","以血换伤，攻击汲取","连击增加暴击，技能闪避","每轮引星蓄魔，技能冻结","每次锻造额外磨刀，可熔炼遗物")
internal val rooms=listOf("战斗","精英","守门人","奇遇","商人","篝火","宝箱","祭坛","铁匠","暗室","诅咒","赌桌")
internal val relics="""破碎王冠|最大生命减三成，伤害增加六成
贪婪金币|每50金增加5%伤害，最多30%
生锈铃铛|三回合一震，普通敌人停手一轮
不灭烛火|每局第一次死亡回复30%生命
血色酒杯|过量汲取转为本轮护甲
空白契约|每个诅咒增加10%伤害
懦夫勋章|未出手的回合多6甲
赌徒骰子|回合开始行动点随机增减1
倒置沙漏|第三轮多一个完整行动回合
玻璃大剑|直伤翻倍，承伤增加75%
沉默之书|禁用技能，普通攻击强化75%
永恒齿轮|锻造时额外强化一项装备
失落珍珠|每进新区进化一次
黑猫吊坠|闪避后下次必暴
双生匕首|每场首次攻击多一击
猎鹰眼|暴击率加18%
断刃|暴击伤害加一倍
血牙|命中恢复2点
镜片|受击反弹4点
龟纹盾|格挡多4甲
攻城槌|直伤附加一半护甲
毒囊|攻击叠3毒
火绒|攻击叠3火
寒玉|第三次攻击冻住敌人
软靴|闪避加18%
骨哨|每轮召唤物造成6伤
血誓|攻击献祭2生命，增加8伤
黑纸|每个诅咒加3甲
幸运草|每战多得15金
焰心|燃烧层数翻倍
蛇蜕|中毒不再衰减
碎冰凿|对冻结目标加15伤
水银|闪避后反击12伤
铜刺|格挡时造成4伤
藤甲|每轮开始有5甲
琥珀|战后回复5点
牙签|每三击额外造成9伤
雷瓶|技能附带12伤
雾灯|低于半血增加15%闪避
斑驳面罩|敌人蓄力时受伤减4
骨骰|四分之一概率直伤加倍
空瓶|药剂效果增加12点
酿酒壶|战后有三成概率补药
短笛|召唤物翻倍
红绳|低血攻击增加10
银勺|营火回复翻倍
旧图|每次探索暗室获得30金
护符|诅咒的每轮反噬减少2
裁纸刀|首次攻击必定暴击
蓄电池|首轮多1行动点
蓝宝石|每轮额外蓄2魔
琉璃|技能叠4冰
雪花|冰冻时回复4生命
冰灯|每轮积1冰
碳笔|攻击多1火
焰冠|点燃时额外造成5伤
绿蜡|每轮加2毒
藤根|毒伤回复2点
火羽|燃烧时格挡多5甲
流星铁|锻造攻击额外加2
勇气奖章|对精英增伤25%
银盾|对首领承伤减3
水晶球|每第五轮额外1行动点
棉花|每次受到的伤害减2
旧饭盒|每进一区回复15点
纸风车|同轮第三击回1点行动力
风铃|每轮首次攻击加5
裂纹石|破甲意图改为普通伤害
花枝|药剂附带10甲
月光片|满血直伤增加30%
瘟疫戒|毒伤提高一半
点火器|技能引爆燃烧层数
铜钱剑|每次攻击入账1金
旅者袋|商店打七折
石墙|护甲保留一半
秃鹫羽|击杀敌人最大生命加1
残卷|每次献祭叠2毒
木偶|无召唤时唤出小鸦，有召唤时加3伤
熄星|每次技能减1敌方攻击，最多5
风铃羽|每场首轮造成18伤""".lines().map{it.split('|')}

internal val tales="""墙内的敲击|三声，停一下，又三声。墙里有人回应你。|砸开石墙|回敲三下
废弃矿车|车轨一路斜进黑暗。|乘车|推车探路
矿灯|一只手从灯油里伸出。|握手|添油
工钱|信封上印着陌生的工号。|拆信|送去工棚
金线|岩层中亮起细细一条金线。|挖矿|取样
氧气井|井底有一线冷风。|下井|点支蜡烛
盐洞|盐雕的眼睛在往下滴水。|尝一滴|接一瓶
逃兵|矿工正试着撬掉脚镣。|帮他|递钥匙
钟乳石|石笋似乎在呼吸。|凿开|沿边走
裂隙|通道只能容下一人。|卸甲钻过|用绳探深
升降机|底板缺了两颗钉子。|跳上去|修理
最后一班|工头问你是否愿意接他的班。|接班|要预支
酸雨|叶尖滴着紫色的雨。|摘叶|收集雨水
戴冠的蛙|它要你跪下。|照办|献礼
婚纱|一条白纱缠住你的脚。|割断|解结
活篱笆|灌木丛合拢了。|冲过去|浇水
果核|里面有小小的心跳。|种下|交给鸟
蘑菇圈|跳舞的小人伸出手。|共舞|看一会
倒挂花|花朵长着一张人脸。|问名字|撒盐
蜘蛛信使|背上的包裹写着你的名字。|签收|退回
蜜室|蜂群守着一座小小的墓。|取蜜|献花
腐泉|银币落入泉中，浮起一片叶。|许愿|捞叶
河妖|它要你讲一个秘密。|说真话|编一个
药草间|药柜里有两只瓶子。|喝红的|拿蓝的
无字经|墨水从纸上流回笔尖。|续写|合书
穹顶|玻璃碎片拼出你的脸。|打碎|遮住
默祷|众人忽然一齐转身。|加入|鞠躬
礼拜日|门口的告示禁止发声。|唱歌|脱鞋
告解室|有个声音认出了你。|开门|坦白
墓志铭|石碑写着明天的日期。|改字|擦去
圣杯|光从杯底漏了出来。|饮尽|接住光
管风琴|有人在琴凳上留了位置。|按键|拉风箱
烛台|火苗投下两道影子。|吹灭|剪烛芯
守夜人|老人想用十年睡眠换一刻清醒。|唤醒他|点香
印玺|落印后将终身沉默。|盖印|藏起
修女|她的针穿过一件透明的袍子。|试穿|穿针
熟悉的铁匠|有人反复锤打一块永不成形的铁，背影像极了 Ashe。|喊住他|递去冷水
熔金河|河面漂着一艘铁船。|登船|捞渣
王座|王冠比椅子大了整整一圈。|戴上|拆宝石
发条兵|它的钥匙还在转。|拧紧|停下它
断桥|桥下有人招手。|跃下|扔绳
熔炉|火焰在问你要什么。|力量|药
红热的锁|锁孔里伸出一条舌头。|撬门|泼水
逃离王城|一群孩子认识出城的路。|跟着跑|给路费
黑烟|烟里能看见一个旧日王国。|走进去|画下来
盔甲|空壳里面传出笑声。|穿上|敲一下
铁轨|通向熔池的轨道刚刚铺好。|拆铁|看地图
御厨|国王的汤里少了一味药。|试汤|添盐
星盘|星星沿着掌纹旋转。|拨快|拨慢
落星|一颗星落在你手里。|握紧|放飞
终点站|车票的终点写着昨天。|上车|退票
月食|月亮缺了一块。|补上|观测
黑洞|你听见儿时的歌。|靠近|捂耳
沙漏|沙子向上流。|倒转|等候
回声|对面说出了你还没说的话。|反驳|倾听
梦游者|他在真空中行走。|叫醒|引路
镜海|倒影正从水下敲你的鞋底。|换位|扔石
天文台|镜片对准了珍珠小镇。|转动|擦亮
虚线|路在你走过后消失。|回头|做个记号
无名墓|星尘下压着一封家书。|拆信|送回
不存在的商店|老板只收记忆。拿一件遗物或一部分生命上限换货吗？|交出遗物|交出体力
迷路的猫|它叼着刻有镇名的钥匙。|跟上|喂食
破水壶|水正往天花板滴。|接水|补洞
赌鬼|他把最后一枚牙齿押上了。|跟注|劝退
借火|提灯人认错了朋友。|冒认|解释
小小商队|车轮陷入了泥里。|推车|借铲
老歌|留声机的唱针卡住了。|换针|上弦
纸船|一只写着秋字的小船漂过来。|上船|放走
篝火旁|陌生人递来半块面包。|吃下|回礼
灰鸽|它顽固地挡在路中央。|抱走|喂米
逃犯|身后的脚步越来越近。|藏起他|打掩护
旧相片|照片上的人逐渐模糊。|冲洗|装框
钥匙串|只有一把是真的。|盲选|称重
破鼓|敲一下就会下雨。|敲三次|敲一次
茶摊|老板不肯告诉你茶的名字。|一饮而尽|闻香
缺角棋盘|执红的一方还有一步棋。|落子|认输
小恶魔|她用尾巴遮住了牌。|抽牌|请她翻面
许愿池|池底有你想要的东西。|跳下去|扔硬币
背包客|他想交换一段旅途。|交换|送行
归途|木门后传来餐厅的碗筷声。|推门|敲门""".lines().map{it.split('|')}

internal class Tower(val data:JSONObject=JSONObject(),val rng:Random=Random.Default){
    fun n(k:String)=data.optInt(k)
    fun put(k:String,v:Int){data.put(k,v)}
    fun add(k:String,v:Int){put(k,n(k)+v)}
    val floor get()=n("floor")
    val fifty get()=n("layout")==50
    val zone get()=if(fifty) ((floor-1)/10%5).coerceIn(0,4) else ((floor-1)/6%5).coerceIn(0,4)
    val room get()=n("room")
    val job get()=n("job")
    val hp get()=n("hp")
    val enemy get()=n("enemy")
    val phase get()=data.optString("phase","start")
    val message get()=data.optString("log")
    fun tell(s:String){data.put("log",s)}
    fun has(i:Int)=n("r$i")==1
    fun bonus(i:Int,value:Int)=if(has(i))value else 0
    fun change(s:String){data.put("phase",s)}
    fun heal(amount:Int){put("hp",min(n("max"),hp+amount))}
    fun start(j:Int){
        require(j in jobs.indices)
        put("job",j);put("max",if(j==1)74 else 86);heal(100)
        put("power",7);put("gold",28);put("pot",2);put("floor",1)
        enter(0)
    }
    fun legacy(s:String?){
        if(s==null || data.length()!=0)return
        val v=s.split(",").mapNotNull{it.toIntOrNull()}
        if(v.size!=12 || v[0] !in 1..20 || v[1]<=0)return
        start(0)
        listOf("floor","hp","max","power","def","leech","pot").forEachIndexed{i,k->put(k,v[i])}
        enter(if(floor%6==0)2 else 0)
        tell("已沿用旧塔的层数、生命和装备，在本层入口重新集结。")
    }
    fun grant(i:Int){
        if(i !in relics.indices||has(i)){add("gold",16);return}
        put("r$i",1);put("found$i",1)
        if(i==0){val before=n("max");put("max",max(1,before*7/10));if(fifty)put("crownCost",before-n("max"));heal(0)}
    }
    fun drop(i:Int){
        if(!has(i))return
        put("r$i",0)
        if(i==0)add("max",if(fifty)n("crownCost") else n("max")*3/7)
    }
    fun loot(){
        change("loot")
        val choices=relics.indices.filterNot(::has).shuffled(rng)
        for(i in 0..2)put("pick$i",choices.getOrNull(i)?:-1)
    }
    fun next(){
        if(hp<=0){finish();return}
        if(floor==30 && n("endless")==0){change("victory");tell("塔顶比地底更深。最后一页星图，画着你来时的码头。");return}
        add("floor",1)
        if(floor%6==1){
            heal(bonus(64,15))
            if(has(12))add(listOf("power","def","leech").random(rng),1)
        }
        change("route")
        val choices=(3..11).toList().shuffled(rng)
        put("left",if(rng.nextBoolean())0 else 1)
        put("middle",choices[0]);put("right",if(floor%6==5)5 else choices[1])
        if(n("secret")==1&&floor%6!=0){
            put("middle",9);put("secret",0)
        }
        if(n("right")==n("middle"))put("right",choices.first{it!=n("middle")})
    }
    fun routes()=if(floor%6==0)listOf(2) else listOf(n("left"),n("middle"),n("right"))
    fun enter(i:Int){
        put("room",i)
        change("room")
        tell(rooms[i]+" · "+regions[zone])
        if(i==3){
            val pool=(zone*12 until zone*12+12)+(60..79)
            val event=(if(rng.nextInt(4)==0)pool.drop(12) else pool.take(12)).random(rng)
            put("story",event);put("saw$event",1)
        }
        if(i<=2){
            change("fight")
            val life=(15+floor*4)*listOf(10,15,23)[i]/10
            put("enemy",life);put("full",life)
            put("met$zone/$i",1)
            listOf("turn","armor","poison","fire","ice","freeze","combo","hits","magic","weak","evade","forced","extra").forEach{put(it,0)}
            put("magic",n("rune"))
            begin()
        }
    }
    val boss get()=room==2
    val angry get()=boss&&enemy*2<=n("full")
    val intent get()=(n("turn")+zone+if(angry)1 else 0)%4
    val hit get()=max(1,4+floor/2+room*2+(if(intent==2)5 else 0)+(if(angry)4 else 0)-n("weak")-(if(n("ward")>0)4 else 0))
    val pierce get()=intent==3&&!has(67)
    val danger get()=if(n("freeze")>0)0 else max(0,hit-n("def")-bonus(63,2)-
        (if(boss)bonus(61,3) else 0)-(if(intent==2)bonus(39,4) else 0)-
        (if(pierce)0 else n("armor")))*(if(has(9))175 else 100)/100
    val move get()=when{
        n("freeze")>0->"冻结"
        pierce->"破甲"
        intent==1->"反击 · 每击反伤2"
        intent==2->"重击"
        else->"斩击"
    }
    fun begin(){
        add("turn",1)
        val t=n("turn")
        for(k in listOf("guards","combo","evade"))put(k,0)
        put("ap",3+(if(t==1)n("speed") else 0)+(if(has(7))rng.nextInt(-1,2) else 0)+(if(t==1)bonus(49,1) else 0)+(if(t%5==0)bonus(62,1) else 0))
        put("speed",0)
        put("armor",bonus(74,n("armor")/2)+bonus(34,5)+bonus(27,n("curse")*3))
        add("magic",bonus(50,2)+if(job==3)3 else 0)
        add("ice",bonus(53,1));add("poison",bonus(56,2))
        if(has(2)&&room==0&&t%3==0)put("freeze",1)
        if(boss&&angry&&t%2==0){
            when(zone){
                0->put("armor",0)
                1->add("enemy",min(6,n("full")-enemy))
                2->put("ap",max(1,n("ap")-1))
                3->add("hp",-2)
                4->put("magic",0)
            }
        }
        if(t==1)add("enemy",-bonus(79,18))
        finish()
    }
    // Voluntarily ending the fight concedes the run, even with an unused revive.
    fun concede() {
        if (phase != "fight") return
        put("hp", 0)
        if(modern)say(39)
        change("lost")
        tell("你在第 ${floor} 层结束了战斗。Ashe 把你带回了镇上。")
    }

    fun finish(){
        if(hp<=0 && has(3)&&n("revived")==0){put("revived",1);put("hp",max(1,n("max")*3/10));tell("烛火重新亮了。")}
        if(hp<=0){change("lost");put("hp",0);tell("Ashe 把你背出了塔。下次再来。");return}
        if(phase=="fight"&&enemy<=0){
            for(k in listOf("ally","ward"))put(k,max(0,n(k)-1))
            val cash=12+room*8+bonus(28,15)
            add("gold",cash);heal(bonus(35,5));add("max",bonus(75,1))
            if(has(42)&&rng.nextInt(10)<3)add("pot",1)
            if(boss){add("power",2);heal(14);add("pot",1)}
            tell("击破守卫 · +$cash 金"+if(boss)"   攻击 +2，回复14，药剂 +1" else "")
            loot()
        }
    }
    fun act(a:Int){
        if(modern){forgeAction(a);return}
        if(fifty) { climbAction(a); return }
        if(phase!="fight"||a !in 0..4)return
        val cost=listOf(1,1,2,0,0)[a]
        if(n("ap")<cost || a==2&&has(10) || a==3&&(n("pot")<1||hp>=n("max")))return
        add("ap",-cost)
        when(a){
            0,2->{
                val skill=a==2
                val sacrifice=bonus(26,2)+if(skill&&job==1)5 else 0
                add("hp",-min(hp-1,sacrifice))
                add("combo",1);add("hits",1)
                val crit=n("forced")==1 || has(48)&&n("hits")==1 ||
                    rng.nextInt(100)<8+bonus(15,18)+(if(job==2)n("combo")*10 else 0)
                put("forced",0)
                var raw=n("power")+bonus(20,n("armor")/2)+bonus(26,8)+rng.nextInt(3)
                if(n("freeze")>0)raw+=bonus(31,15)
                if(n("combo")==1)raw+=bonus(66,5)
                if(n("hits")%3==0)raw+=bonus(36,9)
                if(hp*2<=n("max"))raw+=bonus(44,10)
                if(has(65)&&n("combo")==3)add("ap",1)
                if(skill){
                    raw+=n("power")+bonus(37,12)+n("magic")
                    put("magic",0);add("ice",bonus(51,4))
                    if(has(78))put("weak",min(5,n("weak")+1))
                    if(has(71)){raw+=n("fire")*2;put("fire",0)}
                    when(job){
                        0->{raw+=n("armor");add("armor",5)}
                        1->raw+=15
                        2->put("evade",1)
                        3->add("ice",4)
                        4->raw+=n("def")+n("forge")
                    }
                }
                val factor=100+bonus(0,60)+bonus(1,min(30,n("gold")/50*5))+bonus(5,n("curse")*10)+
                    (if(!skill)bonus(10,75) else 0)+(if(hp==n("max"))bonus(69,30) else 0)+(if(room==1)bonus(60,25) else 0)
                var damage=raw*factor/100
                if(crit)damage*=2+bonus(16,1)
                if(has(9))damage*=2
                if(has(14)&&n("hits")==1)damage*=2
                if(has(40)&&rng.nextInt(4)==0)damage*=2
                add("enemy",-damage)
                add("gold",bonus(72,1))
                add("poison",bonus(21,3)+if(sacrifice>0)bonus(76,2) else 0)
                add("fire",(bonus(22,3)+bonus(54,1))*(1+bonus(29,1)))
                if(has(23)&&n("hits")%3==0)add("ice",4)
                if(n("ice")>=4){put("freeze",1);put("ice",0);heal(bonus(52,4))}
                val drain=n("leech")+bonus(17,2)+(if(job==1)2 else 0)
                if(has(4))add("armor",max(0,hp+drain-n("max")))
                heal(drain)
                if(enemy>0&&intent==1&&n("freeze")==0)add("hp",-2)
                tell((if(crit)"暴击！" else "")+"造成 $damage 伤害"+if(sacrifice>0)" · 血祭 $sacrifice" else "")
            }
            1->{
                val guard=(7+n("def")+bonus(19,4)+(if(n("fire")>0)bonus(58,5) else 0))/(1+n("guards")*2)
                add("armor",guard);add("guards",1);add("enemy",-bonus(33,4))
                tell("护甲 +$guard。本轮再次格挡收益降低。")
            }
            3->{heal(24+bonus(41,12));add("armor",bonus(68,10));add("pot",-1);tell("用了一瓶药。")}
            4->{
                if(has(8)&&n("turn")==3&&n("extra")==0){put("extra",1);put("ap",3);tell("沙漏翻转，再行动一次。");return}
                if(n("combo")==0)add("armor",bonus(6,6))
                val poison=n("poison")
                val fire=n("fire")
                val summon=(bonus(25,6)+bonus(77,3)+(if(n("ally")>0)6 else 0))*(1+bonus(43,1))
                val dot=poison+bonus(70,poison/2)+fire+summon+(if(fire>0)bonus(55,5) else 0)+(if(fire*poison>0)8 else 0)
                add("enemy",-dot)
                if(poison>0){heal(bonus(57,2));if(!has(30))add("poison",-1)}
                put("fire",fire/2)
                val dodge=n("evade")==1 || rng.nextInt(100)<bonus(24,18)+(if(hp*2<n("max"))bonus(38,15) else 0)
                var loss=0
                if(enemy>0&&n("freeze")==0){
                    if(dodge){add("enemy",-bonus(32,12));put("forced",bonus(13,1))}
                    else {
                        loss=danger
                        if(n("guards")>0&&job==0)add("enemy",-5)
                        if(loss>0)add("enemy",-bonus(18,4))
                    }
                }
                loss+=max(0,n("curse")-bonus(47,2))
                add("hp",-loss)
                put("freeze",0)
                tell((if(dodge)"闪避！" else "")+"损失 $loss 生命，持续伤害 $dot。")
                finish()
                if(phase=="fight")begin()
                return
            }
        }
        finish()
    }
    fun choose(i:Int,closeToAshe:Boolean=false){
        if(modern){selectForge(i,closeToAshe);return}
        if(fifty) { climbChoice(i,closeToAshe); return }
        when(phase){
            "loot"->{
                if(i !in 0..3)return
                val k=n("pick$i")
                if(i==3 || k<0){ add("power",2);tell("磨刀 · 攻击 +2") }
                else {grant(k);tell("获得 "+relics[k][0])}
                next()
            }
            "route"->if(i in routes())enter(i)
            "room"->resolve(i,closeToAshe)
            "victory"->if(i==0){put("endless",1);next()} else change("retired")
        }
    }
    // Each tale assigns two consequences. A hint shows the stakes before choosing.
    fun consequence(ev:Int,i:Int):Char {
        val pair=when(ev){
            1->"RG";2->"FW";3->"GK";4->"SG";5->"BH";6->"HP";7->"AD";8->"FB";9->"DS";10->"EG";11->"WG"
            12->"JP";13->"LC";14->"SX";15->"ER";16->"UH";17->"LG";18->"WC";19->"RJ";20->"FK";21->"UL";22->"CM";23->"HP"
            24->"MX";25->"FA";26->"DW";27->"BR";28->"KC";29->"UX";30->"HP";31->"ME";32->"SH";33->"LP";34->"WC";35->"DA"
            36->"SG";37->"ER";38->"WG";39->"FS";40->"BK";41->"SP";42->"LD";43->"XE";44->"MJ";45->"DA";46->"SR";47->"HP"
            48->"LE";49->"MG";50->"XG";51->"JU";52->"BR";53->"EM";54->"WK";55->"UH";56->"JD";57->"RM";58->"FA";59->"KG"
            61->"KH";62->"PD";63->"LG";64->"WX";65->"AG";66->"MS";67->"EH";68->"HX";70->"CK";71->"XG";72->"LK"
            73->"FB";74->"HP";75->"AG";76->"LR";77->"BU";78->"JM";else->"EH"
        }
        return pair[i]
    }
    fun decision(i:Int,friend:Boolean):String{
        val ev=n("story")
        val clue=when {
            ev==0->if(i==0)"−6生命 · 未知遭遇" else "暗号"
            ev==36&&friend->"故人"
            ev==60->if(i==0)"交换一件遗物" else "−10生命上限"
            ev==69->if(i==0)"随行" else "药剂"
            else->when(consequence(ev,i)){
                'R'->"遗物";'G'->"金币";'S'->"攻击";'W'->"诅咒换力量";'X'->"净化";'P'->"药剂";'H'->"回复"
                'K'->"暗室线索";'B'->"精英";'F'->"生命换遗物";'E'->"额外行动";'L'->"赌运气"
                'D'->"护甲";'A'->"临时同伴";'C'->"护符";'M'->"魔力";'U'->"生命上限";else->"汲取"
            }
        }
        return tales[ev][i+2]+"  ·  "+clue
    }
    private fun event(ev:Int,i:Int){
        val outcome=when(consequence(ev,i)){
            'G'->{val cash=12+ev%21;add("gold",cash);"钱袋多了 $cash 金。"}
            'S'->{add("power",2);"武器更顺手了，攻击 +2。"}
            'D'->{add("def",1);"护甲加固，防御 +1。"}
            'P'->{add("pot",1);"拿到一瓶药。"}
            'H'->{heal(16);"休整，恢复16。"}
            'U'->{add("max",8);heal(8);"生命上限 +8。"}
            'X'->{put("curse",max(0,n("curse")-1));heal(5);"洗去一层诅咒，恢复5。"}
            'M'->{add("rune",2);"符文亮起，每场开局多2魔力。"}
            'W'->{add("curse",1);add("power",5);"契约生效，攻击 +5，每轮多受1伤。"}
            'K'->{put("echo",1);put("secret",1);"拿到暗号。下个岔路会出现暗室。"}
            'E'->{add("speed",1);"下一战首轮额外1行动。"}
            'A'->{put("ally",2);"新同伴将助战两场，每回合额外6伤。"}
            'C'->{put("ward",2);"接下来两场战斗，敌方攻击 −4。"}
            'B'->{enter(1);return}
            'F'->{
                add("hp",-7);finish()
                if(phase!="room")return
                tell("${tales[ev][2]} · 失去7生命，发现遗物。");loot();return
            }
            'L'->if(rng.nextBoolean()){add("gold",45);"赢下45金。"}else{add("hp",-5);"输了，受伤5点。"}
            'R'->{loot();return}
            else->{add("leech",1);"汲取 +1。"}
        }
        tell(tales[ev][2+i]+" · "+outcome)
    }
    val price get()=if(has(73))14 else 20
    fun resolve(i:Int,friend:Boolean){
        if(i !in 0..2)return
        if(i==2){tell("绕过了"+rooms[room]);next();return}
        val pay=when(room){4->price;8->12;11->10;else->0}
        if(n("gold")<pay){tell("金币不够，可以离开。");return}
        add("gold",-pay)
        fun forge(){
            add("forge",1)
            if(i==0)add("power",3+bonus(59,2)) else add("def",2)
            if(has(11))add(if(rng.nextBoolean())"def" else "power",1)
            if(job==4)add("power",1)
            tell("重铸完成，攻击 ${n("power")}，防御 ${n("def")}。")
        }
        when(room){
            3->{
                val ev=n("story")
                when{
                    ev==0&&i==1->{put("echo",1);tell("隔墙的人教会了你一段暗号。下次进暗室有用。")}
                    ev==0->{add("hp",-6);if(hp<=0){finish();if(hp>0)next();return};if(rng.nextBoolean()){enter(1);return};add("gold",50);tell("救出商人，获得 50 金。")}
                    ev==36&&friend->{forge();grant(11);tell("Ashe 认出了你，留下永恒齿轮和一封旧信。");put("letter",1)}
                    ev==60->{
                        if(i==0){
                            val old=relics.indices.lastOrNull(::has)?:run{tell("没有遗物可以交付。");return}
                            drop(old)
                        }else {if(n("max")<=12){tell("生命上限太低。");return};add("max",-10);heal(0)}
                        loot();return
                    }
                    ev==69 && i==0->{grant(79);tell("它钻进了背包。获得风铃羽。")}
                    ev==69->{add("pot",1);tell("它留下了一瓶药。")}
                    else->{event(ev,i);if(phase!="room")return}
                }
            }
            4->if(i==0){add("pot",2);tell("购入两瓶药。")}else{loot();return}
            5->if(i==0){heal(30+bonus(45,30));tell("在余烬旁睡了一觉。")} else forge()
            6->if(i==0){loot();return}else{add("gold",34);tell("捡到34金。")}
            7->if(i==0){add("max",12);heal(12);tell("生命上限 +12。")} else{put("curse",max(0,n("curse")-1));heal(8);tell("净化，回复8。")}
            8->forge()
            9->{
                add("gold",bonus(46,30))
                if(n("echo")==1){add("gold",45);put("echo",0)}
                if(i==0){loot();return}else{add("leech",1);tell("从影子身上学会了汲取。")}
            }
            10->{
                add("curse",1)
                if(i==0){add("power",6);tell("献祭 · 攻击 +6，每轮诅咒 +1。")}else{loot();return}
            }
            11->if(rng.nextBoolean()){if(i==1){loot();return};add("gold",30);tell("赢了30金。")}else tell("硬币从指间滑落。")
        }
        finish()
        if(phase=="room")next()
    }
}

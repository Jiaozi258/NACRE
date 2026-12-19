package com.asmrhelper.ui.games

import com.asmrhelper.ui.games.Cargo.*

internal enum class Cargo(val title: String, val use: String) {
    KEY("铜钥匙","开锁或刺击"), COIN("硬币","买通守卫"), LOAF("面包","吞下恢复 2 肉或分给跟班"),
    MAGNET("磁铁","开铁锁，闸机会吸住你"), BOLT("螺丝","吞下获得 2 护甲"), CHIP("芯片","干扰机器"),
    INK("印章","伪造通行证"), MUSHROOM("怪菇","吞下恢复 3 肉或长出 3 羽"), WATCH("怀表","阻断钟声")
}

internal enum class Talent(val title: String, val rule: String) {
    IRON("废铁鸽","每件吞下的硬物使啄击伤害加 1"),
    FLOCK("面包教主","分面包多招一只跟班，每名跟班加 1 啄击"),
    BLUFF("空嘴骗子","空嘴说谎不加追捕，首领战可用谎言抵消攻击"),
    HEAVY("肥鸽","肉上限加 4，肉达到 7 时啄击加 2"),
    TECH("赛博鸽","携带芯片时飞行少耗 1 羽，飞扑加 2"),
    WING("剪风客","每场首领战首回合飞扑免费，飞扑加 1"),
    GHOST("夜行者","每站首次丢弃嘴中物品可减少 2 追捕"),
    CLOCK("倒钟人","每次首领战的偶数回合抵挡 1 点攻击"),
    HERB("药膳师","吞下食物额外恢复 1 肉和 1 羽"),
    LUCK("假币商","花硬币时获得 2 护甲，假币也能通用")
}

internal data class Site(val title:String, val story:String, val action:String, val reward:Cargo,
                         val toll:Int, val tool:Cargo, val trick:String)
internal data class Chief(val title:String, val plans:List<String>, val weak:Cargo)
internal data class District(val name:String, val rule:String, val sites:List<Site>, val chiefs:List<Chief>)

// Each consecutive pair in the shuffled district deck is a genuine fork. Toll is paid in pursuit.
internal val districts = listOf(
    District("天台鸽舍","高空顺风，飞离事件少耗 1 羽。",listOf(
        Site("断线风筝","风筝上缠着一把钥匙。楼下有人猛收线。","咬断棉线",KEY,2,BOLT,"压住线轴"),
        Site("欠租的鼠洞","房东把老鼠锁在信箱里，箱门贴着封条。","顶开箱门，救出老鼠",COIN,2,KEY,"悄悄救鼠"),
        Site("失物天线","天线还在播昨夜的天气。预报说今天会下鸽子。","拆下接收器",CHIP,1,MAGNET,"吸出线路板"),
        Site("空中婚礼","新郎飞走了，新娘在拍卖戒指。","冒充司仪收礼",COIN,2,INK,"出示离婚证"),
        Site("晾衣绳","一排白衬衣在风里排练集体招魂。","钻进口袋",WATCH,1,KEY,"挑开衣夹"),
        Site("烤箱通风口","暖气里有酵母味，也有一根眼熟的羽毛。","偷走早餐",LOAF,1,CHIP,"关停风扇"),
        Site("鸽舍修理铺","师傅说，两件废铁也能拼出一双翅膀。","翻找零件",BOLT,1,MAGNET,"吸起散件"),
        Site("无主公章","一枚印章正在给风盖戳。","截下一阵风",INK,2,WATCH,"让风迟到"),
        Site("避雷针","雷刚落下，铁钉全朝一个方向站好。","拔走磁芯",MAGNET,2,BOLT,"给雷电接地"),
        Site("水塔花园","管理员给蘑菇都起了你的名字。","采下同名者",MUSHROOM,1,COIN,"买下冠名权")
    ),listOf(Chief("查岗的鸽王",listOf("查验脚环","俯冲点名","召集禁卫"),INK),
        Chief("讨债的房东",listOf("锁门","加收滞纳金","没收押金"),COIN))),
    District("雨夜菜市场","食物摊多送 1 肉，搜刮的响声额外增加 1 追捕。",listOf(
        Site("猫与铁笼","笼里的信鸽知道近路，砧板下的猫在打呼。","撞开铁笼救鸽",KEY,2,MAGNET,"隔空开笼救鸽"),
        Site("鱼摊","老板说会飞的鱼要另收空运费。","从秤盘底摸钱",COIN,1,LOAF,"引开守摊猫"),
        Site("过期面包房","昨天的招牌被翻了个面，又成了今天。","钻进纸袋",LOAF,1,INK,"盖上免检章"),
        Site("电子秤","屏幕写着你的净重，还贴心地扣了骨头。","卸下电池盖",CHIP,2,BOLT,"拧开后盖"),
        Site("半价菌棚","一朵蘑菇正在模仿你的心跳。","摘下它",MUSHROOM,1,COIN,"买走整簇"),
        Site("冰库","冰里冻着去年冬天的最后一分钟。","啄开冰块",WATCH,2,KEY,"打开温控箱"),
        Site("夜班磨刀匠","他的围裙上印着本店不接急件。","摸走磨刀机零件",BOLT,1,CHIP,"切换静音档"),
        Site("走失招领处","公告上写着，谁的肉丢了请自行认领。","认领印章",INK,2,WATCH,"篡改登记时间"),
        Site("废锅拍卖","十口锅叠在一起，中间夹着强力磁铁。","掀开锅盖",MAGNET,2,COIN,"竞拍整套"),
        Site("姜汤铺","锅底的面包正在学习游泳。","救起面包",LOAF,1,MUSHROOM,"用菌汤交换")
    ),listOf(Chief("缺斤少两的秤",listOf("吞下砝码","虚报体重","倒扣秤盘"),BOLT),
        Chief("剁肉师傅",listOf("试刀","横扫砧板","掀起锅盖"),LOAF))),
    District("地铁末班车","走右侧快线少加 1 追捕。携带磁铁会招来闸机。",listOf(
        Site("无人售票机","机器拒收纸币，却向你索要一个童年。","踹退币口",COIN,1,CHIP,"调用退款"),
        Site("反向扶梯","它正以你奔跑的速度后退。","拆下限速器",BOLT,1,MAGNET,"吸停齿轮"),
        Site("错站的旅客","他买了回昨天的票，想把表扔了。","接住怀表",WATCH,2,INK,"改签明天"),
        Site("换乘柜","左边通向右边，右边通向员工休息室。","推开暗格",KEY,2,COIN,"租用储物柜"),
        Site("检修口","屏幕滚动显示，下一站没有下一站。","拔出芯片",CHIP,1,KEY,"打开检修口"),
        Site("流动餐车","餐车上只有一个座位，坐着半条法棍。","认领邻座",LOAF,1,COIN,"买一张站票"),
        Site("报站员","他把你的名字念成了一种菜。","抢走公章",INK,2,CHIP,"修改广播"),
        Site("隧道微光","黑暗里长满了发光的菌子。","跳下月台采菌",MUSHROOM,2,WATCH,"暂停列车"),
        Site("失踪的行李","箱子跟着每个路过的铁罐移动。","咬开拉链",MAGNET,1,KEY,"打开箱锁"),
        Site("最后一节","乘务员把最后一张车票折成了钥匙。","追上乘务员",KEY,1,INK,"出示工作证")
    ),listOf(Chief("验票员",listOf("检查你的胃","撕票","拉响警报"),INK),
        Chief("吞币闸机",listOf("合上挡板","启动电磁铁","补收全票"),CHIP))),
    District("钟楼","每逢偶数站，钟声重演上次拾取。携带怀表可阻止回声。",listOf(
        Site("迟到邮局","柜员已经为你写好了道歉信。","偷取日期章",INK,1,COIN,"支付加急费"),
        Site("长针桥","桥每分钟只和对岸重合一次。","等到整点",WATCH,2,BOLT,"卡住长针"),
        Site("倒影井","你的倒影刚刚把钥匙扔了上来。","张嘴接住",KEY,1,MAGNET,"把它吸过来"),
        Site("发条阁楼","老鼠在发条上跑步给钟楼供电。","抽走螺丝",BOLT,2,LOAF,"请它们吃宵夜"),
        Site("早晨的面包","它还没被烤出来，却已经凉了。","耐心等它出炉",LOAF,1,WATCH,"拨快时间"),
        Site("秒针墓地","退役秒针纷纷指向一小片蘑菇。","挖出蘑菇",MUSHROOM,1,KEY,"打开围栏"),
        Site("复读机","它在重复你明天才会说的话。","取出芯片",CHIP,2,INK,"签发停播令"),
        Site("黄铜钟腹","有人在铜壁上刻下了你的售价。","抠下纪念币",COIN,2,BOLT,"撬起铜片"),
        Site("静止的雨","每滴水都悬在半空，只有磁铁在下坠。","冲过去捡",MAGNET,1,CHIP,"解除悬浮"),
        Site("零点公证处","公证员说你昨天已经死过一次。","偷盖生存证明",INK,1,WATCH,"退回昨天")
    ),listOf(Chief("慢一分钟的钟",listOf("倒转分针","敲响丧钟","抹去一秒"),WATCH),
        Chief("未来的你",listOf("模仿啄击","偷走明天","提前结算"),MUSHROOM)))
)

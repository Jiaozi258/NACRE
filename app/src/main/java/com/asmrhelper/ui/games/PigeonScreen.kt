package com.asmrhelper.ui.games

import android.content.Context
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.asmrhelper.ui.theme.*
import java.time.LocalDate

@Composable
internal fun PigeonScreen(close:()->Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("pigeon_v1",Context.MODE_PRIVATE) }
    val initial = remember { prefs.getString("nest",null) }
    val loaded = remember { runCatching { initial?.let(NestCodec::decode) ?: Nest() } }
    var nest by remember { mutableStateOf(loaded.getOrDefault(Nest())) }
    var bad by remember { mutableStateOf(loaded.isFailure) }
    var drawer by remember { mutableStateOf("") }
    var choice by remember { mutableStateOf(Bird.POST) }
    var seed by remember { mutableStateOf("") }
    var last by remember { mutableLongStateOf(-500L) }
    val clipboard = LocalClipboardManager.current
    val r = nest.run
    fun save(next:Nest) {
        if (nest===next) return
        val now=SystemClock.elapsedRealtime()
        if(now-last<270) return
        last=now
        prefs.edit().putString("nest",NestCodec.encode(next)).apply()
        nest=next
        drawer=""
    }
    fun back() { if(drawer.isEmpty()) close() else drawer="" }
    Dialog(onDismissRequest=::back,properties=DialogProperties(usePlatformDefaultWidth=false,
        dismissOnClickOutside=false)) {
        BackHandler { back() }
        Column(Modifier.fillMaxSize().then(if (Ios) Modifier.pageBackground() else Modifier.background(DarkBackground)).safeDrawingPadding().imePadding()
            .padding(horizontal=18.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                TextButton(onClick=::back) { Text(if(drawer.isEmpty()) "收起" else "返回",color=TextSecondary) }
                Text("肉 的 鸽",Modifier.weight(1f),color=TextPrimary,fontSize=18.sp,fontWeight=FontWeight.Bold,
                    textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                TextButton(onClick={drawer=if(drawer=="鸽谱") "" else "鸽谱"}) { Text("鸽谱",color=LocalAccentColor.current) }
            }
            HorizontalDivider(color=TextHint.copy(alpha=.18f))
            key(drawer,r?.step) {
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                    .padding(vertical=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    when {
                        drawer=="鸽谱" -> {
                            Heading("飞行记录")
                            Note("送达 ${nest.wins}  ·  失手 ${nest.losses}  ·  最远 ${nest.best} 站")
                            Note(nest.endings.joinToString("  /  ").ifBlank { "结局还没写好。" })
                            r?.let {
                                Option("复制本局种子 · ${it.seed}","同一种子与角色可重走相同路线") {
                                    clipboard.setText(AnnotatedString(it.seed.toString()))
                                }
                                Heading("手记 · 最近 32 次记录")
                                it.log.asReversed().forEach { line -> Note(line) }
                                if (it.phase!=Flight.END) Option("放弃这封信","结束当前旅程") { drawer="确认" }
                            }
                            Heading("送信须知")
                            Note("每章五个路口和一场首领战。活过三章即可选择结局或继续飞。每次行动自动保存，收起后可续玩。")
                            Note("肉归零就出局。肉达到 7 时飞离多耗 1 羽。甲抵消伤害，追捕达到 5 会招来猎手，满 6 首领更强。每章第三站可休整。")
                            Note("嘴只能叼一件，捡新物品会替换旧物。胃能藏两件硬物。点行囊管理，吞下的工具也能用。空嘴可说谎，跟班可代挡。")
                            Note("每章两次换羽，变异可叠加。首领战先手，格挡后再扣甲和肉。每晚结束后可寄回物品。普通新局会收到遗物，每日局独立。")
                        }
                        drawer=="确认" -> {
                            Heading("确定要提前回巢吗？")
                            Option("继续赶路","保留当前存档") { drawer="" }
                            Option("放弃本局","计为一次失手") { save(nest.abandon()) }
                        }
                        bad -> {
                            Heading("存档无法读取")
                            Note("原存档已保留。重新开始后会替换损坏的记录。")
                            Option("返回选角","下次出发时重新存档") { bad=false }
                        }
                        drawer=="种子" -> {
                            Heading("输入数字种子")
                            OutlinedTextField(value=seed,onValueChange={seed=it.trim().take(20)},singleLine=true,
                                modifier=Modifier.iosGlass(16.dp,inset=true),
                                shape=if (Ios) themeShape(16.dp) else androidx.compose.material3.OutlinedTextFieldDefaults.shape,
                                label={Text("种子")},isError=seed.isNotBlank() && seed.toLongOrNull()==null)
                            seed.toLongOrNull()?.let { value ->
                                Option("沿旧路线出发","不继承遗物") { save(nest.start(value,choice,true)) }
                            }
                        }
                        r==null -> {
                            Heading("今晚，谁去送信？")
                            Note("你是烤鸽店的送信员，也是今晚菜单上唯一一道菜。")
                            Bird.entries.forEach { bird ->
                                Option(bird.title,bird.skill,choice==bird) { choice=bird }
                            }
                            nest.parcel?.let { Note("上局遗物 · ${it.title}，出发时替换初始物品。") }
                            Option("随机出发","三章 · 十八站") { save(nest.start(kotlin.random.Random.nextLong(),choice,false)) }
                            Option("每日同局","今天的固定路线 · 不继承遗物") { save(nest.start(LocalDate.now().toEpochDay(),choice,true)) }
                            Option("输入种子","重走一条旧路线") { drawer="种子" }
                        }
                        drawer=="行囊" -> {
                            Heading(r.bird.title)
                            Note(r.bird.skill)
                            Note("嘴 · ${r.beak?.title?:"空"}    胃 · ${r.belly.joinToString { it.title }.ifEmpty { "空" }}")
                            (r.belly+listOfNotNull(r.beak)).distinct().forEach { Note(it.title+" · "+it.use) }
                            Journey(r).inventory().forEachIndexed { i,move ->
                                Option(move.title,move.cost) { save(nest.play(r,i,true)) }
                            }
                            Heading("已选变异")
                            r.talents.forEach { Note(it.title+" · "+it.rule) }
                            if(r.talents.isEmpty()) Note("通过第二站后可以选择第一次变异。")
                            if(r.rat) Note("信箱里的老鼠欠你一个人情。")
                            Note(Journey(r).rules)
                        }
                        r.phase==Flight.END -> {
                            Note("种子 ${r.seed}  ·  第 ${r.chapter+1} 章")
                            Heading(r.ending)
                            r.log.takeLast(5).forEach { Note(it) }
                            Option("返回鸽舍","选择新角色") { save(nest.copy(run=null)) }
                            Option("复制战报","把种子和结局分享给朋友") {
                                clipboard.setText(AnnotatedString("《肉的鸽》${r.bird.title} · ${r.ending} · 第 ${r.chapter+1} 章 · 种子 ${r.seed}"))
                            }
                        }
                        else -> {
                            val journey=remember(r) { Journey(r) }
                            val page=journey.page
                            Note("第 ${r.chapter+1} 章    /    ${journey.district.name}    /    ${r.bird.title}")
                            Text("肉 ${r.meat}/${r.cap}    羽 ${r.feather}/6    甲 ${r.armor}    伴 ${r.flock}    追 ${r.chase}/6",
                                color=TextPrimary,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
                            Option("嘴 · ${r.beak?.title?:"空"}    胃 · ${r.belly.size}/2    变异 · ${r.talents.size}","查看行囊与能力    ›") { drawer="行囊" }
                            Heading(page.title)
                            Text(page.body,color=TextPrimary,fontSize=16.sp,lineHeight=25.sp)
                            r.log.takeLast(2).forEach { Note(it) }
                            HorizontalDivider(color=TextHint.copy(alpha=.2f))
                            page.moves.forEachIndexed { i,move ->
                                Option(move.title,move.cost) { save(nest.play(r,i)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun Heading(value:String) {
    Text(value,color=TextPrimary,fontSize=23.sp,lineHeight=31.sp,fontWeight=FontWeight.Bold)
}
@Composable private fun Note(value:String) {
    Text(value,color=TextSecondary,fontSize=14.sp,lineHeight=22.sp)
}
@Composable private fun Option(title:String,hint:String,chosen:Boolean=false,action:()->Unit) {
    val shape=themeShape(16.dp)
    val accent=LocalAccentColor.current
    Column(Modifier.fillMaxWidth().clip(shape).background(if(chosen)accent.copy(alpha=.12f) else DarkSurface)
        .border(1.dp,if(chosen)accent else TextHint.copy(alpha=.24f),shape)
        .clickable(onClick=action).padding(horizontal=16.dp,vertical=12.dp)) {
        Text((if(chosen)"✓  " else "")+title,color=TextPrimary,fontSize=16.sp,fontWeight=FontWeight.SemiBold)
        Note(hint)
    }
}

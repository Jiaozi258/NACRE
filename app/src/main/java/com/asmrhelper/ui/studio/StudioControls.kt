package com.asmrhelper.ui.studio
import com.asmrhelper.ui.components.MotionIcon as Icon
import com.asmrhelper.ui.components.MotionButton as IconButton

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmrhelper.R
import com.asmrhelper.ui.theme.*

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.asmrhelper.ui.components.AppSlider
import com.asmrhelper.ui.components.AppSwitch
import com.asmrhelper.ui.components.AppField
import com.asmrhelper.ui.components.AppButton
import com.asmrhelper.player.*
import com.asmrhelper.domain.model.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.*
import java.io.File
import android.widget.Toast

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.roundToInt

internal val asmrTools = listOf(R.string.play_ambient,R.string.play_breathing,R.string.play_binaural,
    R.string.play_noise_off,R.string.play_spatial_off,R.string.play_haptic,R.string.play_mini_game,
    R.string.play_scene,R.string.play_bookmark,R.string.play_fade_out,R.string.play_fast_forward)
private val musicTools = listOf(R.string.menu_timer,R.string.menu_quality,R.string.menu_effects,R.string.menu_share,R.string.menu_toolbox,R.string.menu_song_info)

internal fun layoutOrder(raw: String,music: Boolean): List<Pair<Int,Boolean>> {
    val ids = if (music) musicTools.indices else asmrTools.indices
    val ordered = raw.split(",").mapNotNull { entry ->
        entry.removePrefix("!").toIntOrNull()?.takeIf { it in ids }?.let { it to !entry.startsWith("!") }
    }.distinctBy { it.first }
    return ordered + ids.filter { id -> ordered.none { it.first == id } }.map { it to (!music || it < 4) }
}
internal fun musicVisible(s: Studio,id: Int) = layoutOrder(s.musicOrder,true).any { it.first == id && it.second }

@Composable internal fun LayoutEditor(s: Studio) {
    val music = s.layoutMusic
    val items = if(music) musicTools else asmrTools
    val order = layoutOrder(if(music) s.musicOrder else s.asmrOrder,music)
    fun save(value:String) {
        if(music) s.musicOrder=value else s.asmrOrder=value
        s.write(if(music) "music" else "asmr",value)
    }
    fun replace(list:List<Pair<Int,Boolean>>) = save(list.joinToString(",") { (i,on)-> if(on) "$i" else "!$i" })
    Row {
        listOf("ASMR","MUSIC").forEachIndexed { i,label ->
            TextButton(onClick={s.layoutMusic=i==1},modifier=Modifier.weight(1f)) {
                Text(label,color=if((i==1)==music) LocalAccentColor.current else TextHint)
            }
        }
    }
    Hint(if(music) tr("编辑更多菜单的快捷栏。隐藏的操作仍可在列表找到。","Hidden shortcuts stay in the More list.")
        else tr("长按拖动或用箭头排序。隐藏项目会移入右上角菜单。","Hold and drag or use arrows. Hidden actions move to More."))
    Group {
        order.forEachIndexed { index,(id,on) ->
            key(music,id) {
                var drag by remember { mutableFloatStateOf(0f) }
                fun move(delta:Int) {
                    val target = (index+delta).coerceIn(order.indices)
                    val list = order.toMutableList()
                    list.add(target,list.removeAt(index))
                    replace(list)
                }
                val mover by rememberUpdatedState<(Int)->Unit> { move(it) }
                Row(Modifier.fillMaxWidth().height(56.dp).graphicsLayer { translationY=drag }
                    .pointerInput(music,id) {
                        detectDragGesturesAfterLongPress(
                            onDragEnd={ mover((drag/size.height).roundToInt());drag=0f },
                            onDragCancel={drag=0f}
                        ) { change, distance -> change.consume();drag+=distance.y }
                    },verticalAlignment=Alignment.CenterVertically) {
                    Text(stringResource(items[id]),Modifier.weight(1f),fontSize=14.sp,color=if(on) TextPrimary else TextHint)
                    IconButton({move(-1)},enabled=index>0) { Icon(Icons.Filled.KeyboardArrowUp,tr("上移","Move up")) }
                    IconButton({move(1)},enabled=index<order.lastIndex) { Icon(Icons.Filled.KeyboardArrowDown,tr("下移","Move down")) }
                    AppSwitch(on,{ v -> replace(order.map { if(it.first==id) id to v else it }) })
                }
            }
        }
    }
    TextButton({save("")}) { Text(tr("恢复默认布局","Reset layout")) }
}

@Composable private fun sourceName(path:String): String {
    val built = AmbientSource.BUILT_IN.firstOrNull { it.sourcePath==path }
    return if(built != null) stringResource(built.labelRes) else File(path).nameWithoutExtension
}

@Composable internal fun MixPanel(s: Studio, random:Boolean) {
    val state by s.vm.uiState.collectAsStateWithLifecycle()
    val active by s.mixer.active.collectAsStateWithLifecycle()
    val failed by s.mixer.failed.collectAsStateWithLifecycle()
    val choices = AmbientSource.BUILT_IN.map { it.sourcePath } + state.ambientAudios
    val tracks = s.plan.tracks
    var draft by remember { mutableStateOf(tracks.ifEmpty { choices.take(2).map { Layer(it) } }) }
    var open by remember { mutableStateOf(false) }
    var solo by remember { mutableStateOf(s.mixer.solo) }
    var name by remember { mutableStateOf("") }
    Hint(tr("主音频","Main") + " · " + state.displayTitle.ifBlank { tr("未播放","Idle") })
    if(random) {
        Hint(tr("主音频保持不变。锁定喜欢的环境声，确认后才会替换。","Keep the main track. Lock layers to keep them. Changes require confirmation."))
        draft.forEachIndexed { i,t ->
            Group { Option(sourceName(t.path)+" · "+tr("锁定","Lock"),t.locked) { on ->
                draft=draft.toMutableList().apply { set(i,t.copy(locked=on)) }
            } }
        }
        AppButton({
            val pool = choices.filterNot { id -> draft.any { it.path==id } }.shuffled().toMutableList()
            draft=draft.map { if(it.locked || pool.isEmpty()) it else it.copy(path=pool.removeAt(0)) }
        },Modifier.fillMaxWidth()) { Text(tr("换一组","Shuffle")) }
        Link(tr("应用到混音台","Apply to mixer")) { s.change(s.plan.copy(tracks=draft));s.panel=Panel.MIX }
        return
    }
    Hint(tr("最多叠加三轨。启动混音会替换单轨环境音。","Up to three layers. Mixing replaces single-track ambience."))
    if(s.running) Link(Panel.TIMER.title(),tr("运行中","Running")) { s.panel=Panel.TIMER }
    tracks.forEachIndexed { index,t ->
        key(t.path) {
            fun update(value:Layer) {
                s.change(s.plan.copy(tracks=s.plan.tracks.map { if(it.path==t.path) value else it }))
            }
            var details by remember { mutableStateOf(false) }
            Group {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(sourceName(t.path),Modifier.weight(1f),fontWeight=FontWeight.SemiBold,color=TextPrimary,maxLines=1,overflow=TextOverflow.Ellipsis)
                    TextButton({solo=if(solo==t.path)null else t.path;s.mixer.solo=solo},enabled=active) {
                        Text(if(solo==t.path) tr("取消独听","Unsolo") else tr("独听","Solo"))
                    }
                    IconButton({details=!details}) { Icon(Icons.Filled.Tune,tr("调整","Adjust"),tint=TextSecondary) }
                }
                if(t.path in failed || t.path !in choices) Text(tr("文件不可用，已跳过","File unavailable, skipped"),color=ErrorRed)
                Line(tr("音量","Volume"),t.gain,0,100,"%"){update(t.copy(gain=it))}
                if(details) {
                    Line(tr("左 ← 声像 → 右","L · Pan · R"),t.pan,-100,100){update(t.copy(pan=it))}
                    Line(tr("渐变","Fade"),t.fade,0,5000," ms",100){update(t.copy(fade=it))}
                    Option(tr("循环","Loop"),t.loop){update(t.copy(loop=it))}
                    TextButton({ s.change(s.plan.copy(tracks=tracks.filterIndexed { k,_ -> k!=index }));solo=null }) {
                        Text(tr("移除此轨","Remove layer"),color=ErrorRed)
                    }
                }
            }
        }
    }
    if(tracks.size<3) {
        Link(tr("添加声音","Add sound"),tracks.size.toString()+" / 3") { open=!open }
        if(open) choices.filterNot { path -> tracks.any { it.path==path } }.forEach { path ->
            Link(sourceName(path)) { s.change(s.plan.copy(tracks=tracks+Layer(path)));open=false;solo=null }
        }
    }
    AppButton({
        if(active) {s.stopSchedule();s.mixer.stop()} else s.playMix()
        solo=null
    },Modifier.fillMaxWidth(),enabled=tracks.isNotEmpty() || active) {
        Text(if(active) tr("停止混音","Stop mix") else tr("开始混音","Start mix"))
    }
    Link(Panel.RANDOM.title()){s.panel=Panel.RANDOM}
    Link(Panel.TIMER.title()){s.panel=Panel.TIMER}
    Group {
        AppField(name,{name=it.take(36)},Modifier.fillMaxWidth(),singleLine=true,
            label={Text(tr("混音场景名称","Mix name"))})
        val key = "mix:"+name.trim()
        TextButton({ s.write(key,s.plan.encode());name="" },enabled=name.isNotBlank()&&!s.prefs.contains(key)) {
            Text(tr("保存混音与时间轴","Save mix and timeline"))
        }
        remember(s.revision){s.prefs.all.keys.filter { it.startsWith("mix:") }.sorted()}.forEach { id ->
            Row(verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    Link(id.removePrefix("mix:")) { s.stopSchedule();s.change(SoundPlan.decode(s.prefs.getString(id,"")!!));solo=null }
                }
                IconButton({s.prefs.edit().remove(id).apply();s.revision++}) { Icon(Icons.Filled.Delete,tr("删除场景","Delete mix"),tint=TextHint) }
            }
        }
    }
}

@Composable private fun CueAction.label()=when(this) {
    CueAction.MAIN -> tr("主音频音量","Main gain")
    CueAction.AMBIENT -> tr("环境音总音量","Mix gain")
    CueAction.AMBIENT_ONLY -> tr("仅保留环境音","Ambience only")
    CueAction.STOP -> tr("全部渐停","Fade all out")
}

@Composable internal fun PlanPanel(s:Studio) {
    val cues=s.plan.cues
    val state by s.vm.uiState.collectAsStateWithLifecycle()
    var index by remember { mutableIntStateOf(-1) }
    var draft by remember { mutableStateOf<SoundCue?>(null) }
    var conflict by remember { mutableStateOf(false) }
    Hint(tr("按播放时长计时。节点时间为渐变开始时刻，暂停时冻结。","Cues start at playback minutes. Pausing holds the clock."))
    if (s.running) Hint((if(s.held) tr("已暂停","Paused") else tr("运行中","Playing"))+" · "+clock(s.elapsedMs))
    Link(Panel.MIX.title(),s.plan.tracks.size.toString()+" / 3"){s.panel=Panel.MIX}
    Group {
        cues.forEachIndexed { i,cue ->
            val level=if(cue.action==CueAction.MAIN||cue.action==CueAction.AMBIENT) " "+cue.level+"%" else ""
            Link(cue.minute.toString()+tr(" 分  "," min  ")+cue.action.label()+level,cue.seconds.toString()+" s") {
                if(!s.running) { index=i;draft=cue;conflict=false }
            }
        }
        if(!s.running) TextButton({ index=-1;draft=SoundCue(5,CueAction.MAIN,60);conflict=false }){Text(tr("添加节点","Add cue"))}
    }
    draft?.let { d ->
        Group {
            Line(tr("第几分钟","Minute"),d.minute,0,180){ draft=d.copy(minute=it) }
            CueAction.entries.forEach { action ->
                TextButton({draft=d.copy(action=action)}) {Text((if(d.action==action)"✓  " else "")+action.label())}
            }
            if(d.action==CueAction.MAIN || d.action==CueAction.AMBIENT) Line(tr("目标音量","Gain"),d.level,0,100,"%"){draft=d.copy(level=it)}
            Line(tr("过渡时间","Transition"),d.seconds,0,60," s"){draft=d.copy(seconds=it)}
            if(conflict) Hint(tr("时间不能重复，停止必须在最后。","Times must be unique. Stop must be last."))
            Row {
                TextButton({
                    val next=(cues.filterIndexed { i,_ -> i!=index }+d).sortedBy { it.minute }
                    val plan=s.plan.copy(cues=next)
                    if(runCatching { plan.checked() }.isFailure) conflict=true
                    else { s.change(plan);draft=null }
                }) {Text(stringResource(R.string.common_save))}
                if(index>=0) TextButton({s.change(s.plan.copy(cues=cues.filterIndexed { i,_ -> i!=index }));draft=null}){Text(tr("删除","Delete"),color=ErrorRed)}
                TextButton({draft=null}){Text(stringResource(R.string.common_cancel))}
            }
        }
    }
    if(state.timerActive) Hint(tr("启动时间轴将取消当前睡眠定时。","Starting cancels the current sleep timer."))
    if(draft==null) AppButton({ if(s.running||s.elapsedMs>0) s.stopSchedule() else s.startSchedule() },
        Modifier.fillMaxWidth(),enabled=cues.isNotEmpty() && (s.plan.tracks.isNotEmpty()||state.playerState.currentAudio!=null || s.running)) {
        Text(if(s.running) tr("结束计划并恢复音量","End and reset levels") else if(s.elapsedMs>0) tr("恢复音量","Reset levels") else tr("启动计划","Start plan"))
    }
}

internal fun clock(ms:Long)="%02d:%02d".format(ms/60000,(ms/1000)%60)

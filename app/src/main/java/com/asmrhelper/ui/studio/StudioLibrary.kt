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

import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable internal fun MarkPanel(s: Studio, night: Boolean) {
    val state by s.vm.uiState.collectAsStateWithLifecycle()
    val song = state.playerState.currentAudio
    val current = song?.stableKey()
    val missing = tr("请先在曲库或播放队列中打开原曲","Please open this track in your library or queue first")
    fun play(mark: Mark, loop: Boolean) {
        if (!s.locate(mark,loop)) Toast.makeText(s.context,missing,Toast.LENGTH_LONG).show()
    }
    if (night) Hint(tr("开启睡眠定时后记录播放操作、书签与结束位置。下次开启将替换本次记录。","A sleep timer records playback actions, the last bookmark and the end position. A new timer replaces the previous record."))
    else if(song!=null) key(current) {
        val limit = state.playerState.durationMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val point = remember { state.playerState.progressMs.coerceIn(0,Int.MAX_VALUE.toLong()).toInt() }
        var start by remember { mutableIntStateOf((point-30000).coerceAtLeast(0)) }
        var end by remember { mutableIntStateOf(point) }
        var name by remember { mutableStateOf("") }
        Group {
            Text(song.title,maxLines=1,overflow=TextOverflow.Ellipsis,color=TextPrimary,fontWeight=FontWeight.SemiBold)
            if (point < 1000 || limit < 1000) Hint(tr("播放一段后重新打开，收藏刚刚听过的片段。","Listen for a few seconds and reopen to save a clip."))
            else {
                Row {
                    listOf(15,30,60).forEach { n ->
                        TextButton({ start=(point-n*1000).coerceAtLeast(0);end=point },Modifier.weight(1f)) {Text("$n s")}
                    }
                }
                Hint(clock(start.toLong())+" — "+clock(end.toLong()))
                val left = (point-120000).coerceAtLeast(0)
                val right = maxOf(point,minOf(point.toLong()+30000,limit.toLong()).toInt())
                Hint(tr("起点","Start"))
                AppSlider(start.toFloat(),{start=it.toInt().coerceAtMost(end-500)},valueRange=left.toFloat()..right.toFloat())
                Hint(tr("终点","End"))
                AppSlider(end.toFloat(),{end=it.toInt().coerceAtLeast(start+500)},valueRange=left.toFloat()..right.toFloat())
                AppField(name,{name=it.take(48)},Modifier.fillMaxWidth(),singleLine=true,label={Text(tr("备注","Note"))})
                AppButton({
                    val mark=Mark(song.stableKey(),song.title,name.trim(),start.toLong(),end.toLong())
                    s.saveClips(listOf(mark)+s.clips.filterNot { it.song==mark.song && it.start==mark.start && it.end==mark.end })
                    name=""
                },Modifier.fillMaxWidth()) {Text(tr("收藏片段","Save clip"))}
            }
        }
    }
    if(!night && s.looping!=null) Link(tr("退出片段循环","Stop clip loop")) {
        s.vm.clearSlice();s.looping=null
    }
    val list=if(night)s.night else s.clips
    if(list.isEmpty()) Hint(tr("还没有记录","Nothing saved yet"))
    var relink by remember { mutableStateOf<Mark?>(null) }
    list.forEach { mark ->
        Group {
            val label = if(night) when(mark.label){
                "start" -> tr("开始定时","Timer started")
                "touch" -> tr("最后一次播放操作","Last playback action")
                "bookmark" -> tr("最后一个书签","Last bookmark")
                else -> tr("定时结束","Timer ended")
            } else mark.label.ifBlank { mark.title }
            Text(label,color=TextPrimary,fontSize=16.sp,fontWeight=FontWeight.Medium)
            if(label!=mark.title) Hint(mark.title)
            Hint(SimpleDateFormat("MM-dd HH:mm",Locale.getDefault()).format(Date(mark.time))+"   ·   "+
                clock(mark.start)+(if(night) "" else " – "+clock(mark.end)))
            Row(verticalAlignment=Alignment.CenterVertically) {
                TextButton({play(mark,!night)}){Text(if(night)tr("续听","Resume") else tr("循环片段","Loop"))}
                if(night) TextButton({play(mark.copy(start=(mark.start-30000L).coerceAtLeast(0L)),false)}) {
                    Text(tr("提前 30 秒","30 s earlier"))
                } else {
                    if(current!=null && current!=mark.song) TextButton({relink=mark}){Text(tr("重新关联","Relink"))}
                    IconButton({s.saveClips(s.clips-mark)}){Icon(Icons.Filled.Delete,tr("删除","Delete"),tint=TextHint)}
                }
            }
            if(relink==mark && current!=null) {
                Hint(tr("关联到正在播放的曲目？","Relink to the current track?"))
                TextButton({ s.saveClips(s.clips.map { if(it==mark) it.copy(song=current,title=song!!.title) else it });relink=null },
                    enabled=state.playerState.durationMs>=mark.end) {Text(song!!.title)}
            }
        }
    }
    if(night && list.isNotEmpty()) TextButton({s.night=emptyList();s.write("night","[]");s.cancelNight()}) {
        Text(tr("清除记录","Clear records"),color=ErrorRed)
    }
}

internal fun checkProfile(text: String): JSONObject = JSONObject(text).also { j ->
    val bands = j.getJSONArray("eq")
    require(bands.length()==10 && (0..9).all { bands.getDouble(it) in -10.0..10.0 })
    require(j.getDouble("pan") in -1.0..1.0)
    SceneEffect.valueOf(j.getString("scene"))
    V3ReverbPreset.valueOf(j.getString("reverb"))
    j.getBoolean("auto")
}

private fun Studio.snapshot(auto:Boolean) = JSONObject()
    .put("eq",JSONArray(vm.eqBandLevels.value)).put("pan",vm.stereoBalance.value)
    .put("scene",vm.currentSceneEffect.value.name).put("reverb",vm.currentV3Reverb.value.name)
    .put("auto",auto).toString()

private fun Studio.applyDevice(text:String) {
    val j=checkProfile(text)
    val eq = j.getJSONArray("eq")
    vm.applyEqPreset(EqPreset("Device",List(10){eq.getDouble(it).toFloat()}))
    vm.setStereoBalance(j.getDouble("pan").toFloat())
    vm.applySceneEffect(SceneEffect.valueOf(j.getString("scene")))
    vm.applyV3Reverb(V3ReverbPreset.valueOf(j.getString("reverb")))
}

@Composable internal fun DeviceWatcher(s:Studio) {
    val am = remember { s.context.getSystemService(AudioManager::class.java) }
    DisposableEffect(am) {
        fun refresh(){
            val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).filter { it.type in setOf(
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_USB_HEADSET,AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_USB_DEVICE) || (android.os.Build.VERSION.SDK_INT >= 31 &&
                (it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)) }
            val device = outputs.singleOrNull()
            s.currentRoute = device?.productName?.toString().orEmpty()
            s.deviceKey = if(device==null || s.currentRoute.isBlank()) "" else "device:"+device.type+":"+s.currentRoute
            if(s.autoKey == s.deviceKey) return
            s.beforeDevice?.let { runCatching { s.applyDevice(it) } }
            s.beforeDevice=null
            s.autoKey=s.deviceKey
            val saved=s.prefs.getString(s.deviceKey,null)
            if(saved!=null && s.deviceKey.isNotEmpty() && checkProfile(saved).getBoolean("auto")) {
                s.beforeDevice=s.snapshot(false)
                runCatching { s.applyDevice(saved) }
            }
        }
        val callback=object:AudioDeviceCallback(){
            override fun onAudioDevicesAdded(addedDevices:Array<out AudioDeviceInfo>)=refresh()
            override fun onAudioDevicesRemoved(removedDevices:Array<out AudioDeviceInfo>)=refresh()
        }
        am.registerAudioDeviceCallback(callback,Handler(Looper.getMainLooper()))
        refresh()
        onDispose { am.unregisterAudioDeviceCallback(callback) }
    }
}

@Composable internal fun DevicePanel(s:Studio) {
    Hint(tr("按设备类型和名称匹配，只切换均衡器、声道和音效，不修改系统音量。同名设备建议手动应用。","Matches by type and name. Only EQ, balance and effects change. Use manual mode for identical names."))
    if(s.deviceKey.isNotEmpty()) key(s.deviceKey) {
        val profile=s.prefs.getString(s.deviceKey,null)
        var auto by remember { mutableStateOf(profile?.let { checkProfile(it).getBoolean("auto") } ?: false) }
        Group {
            Text(s.currentRoute,color=TextPrimary,fontSize=17.sp,fontWeight=FontWeight.Medium)
            Option(tr("下次连接自动应用","Apply on connection"),auto){auto=it}
            AppButton({s.write(s.deviceKey,s.snapshot(auto))},Modifier.fillMaxWidth()) {
                Text(tr("保存当前音效和选项","Save current settings"))
            }
        }
    } else Hint(tr("请连接一台耳机或音箱。无法确定唯一设备时请手动应用。","Connect one output, or manually apply a saved profile."))
    remember(s.revision){s.prefs.all.keys.filter { it.startsWith("device:") }}.forEach { key ->
        Group {
            val json=s.prefs.getString(key,null) ?: return@Group
            Text(key.substringAfter(":").substringAfter(":"),color=TextPrimary)
            Hint(if(checkProfile(json).getBoolean("auto"))tr("自动应用","Automatic") else tr("手动应用","Manual"))
            Row {
                TextButton({ s.applyDevice(json);s.panel=null }){Text(tr("应用","Apply"))}
                TextButton({s.prefs.edit().remove(key).apply();s.revision++}){Text(tr("删除","Delete"),color=ErrorRed)}
            }
        }
    }
}

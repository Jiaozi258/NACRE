package com.asmrhelper.ui.studio

import com.asmrhelper.ui.theme.ThemeStyle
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

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.asmrhelper.data.local.db.entity.*
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private const val MAX_BACKUP = 8*1024*1024
private val groups = listOf("appearance","sounds","library","profiles","sleep")
private val glassRanges = mapOf("glass_light" to 0..200, "glass_blur" to 0..200, "glass_tint" to 0..200,
    "glass_bend" to 0..250, "ios_background" to 0..1)
private val styleKeys = glassRanges.keys + setOf("ios_enabled","ios_blur","ios_feedback","ios_motion","ui_inter","ui_soft","ui_style","animated_scenes","spectrum_style","reduce_motion","soft_accent","soft_music_base","soft_asmr_base") + com.asmrhelper.ui.theme.PlaybackOptions.ranges.keys
private fun AudioEntity.token() = if(sourceId.isNotBlank()) "remote:$sourceId:$sourceSongId"
    else "file:"+filePath.substringAfterLast('/')+":"+durationMs
private fun JSONArray.values() = (0 until length()).map { getString(it) }
private fun JSONObject.keysList() = keys().asSequence().toList()
private fun Studio.style() = context.getSharedPreferences("asmr_settings",Context.MODE_PRIVATE)
private fun Studio.entries(prefix:String) = JSONObject(prefs.all.filterKeys { it.startsWith(prefix) })

private suspend fun Studio.export(groups:Set<String>): JSONObject {
    val out=JSONObject().put("nacre",1)
    if("appearance" in groups) {
        val style=JSONObject(style().all.filterKeys { it in styleKeys })
        // Older copies may only contain ui_soft.
        style.put("ui_style", ThemeStyle.restore(style.optString("ui_style"), style.optBoolean("ui_soft")).name)
        listOf("asmr","music","doubleTap","pure","lyricsEntry","collapseSeconds","awakePages").forEach { key ->
            prefs.all[key]?.let { if(it!="photo") style.put(key,it) }
        }
        if (style.has("awakePages")) style.put("awakeIndependent", prefs.getBoolean("awakeIndependent", false))
        out.put("appearance",style)
    }
    if("profiles" in groups) out.put("profiles",entries("device:"))
    if("sleep" in groups) out.put("sleep",prefs.getString("night","[]"))
    if("sounds" in groups) {
        val sounds=entries("mix:")
        sounds.put("draft",plan.encode())
        sounds.keysList().forEach { key ->
            val item=SoundPlan.decode(sounds.getString(key))
            sounds.put(key,item.copy(tracks=item.tracks.map {
                if(it.path.startsWith("builtin:")) it else it.copy(path=File(it.path).name)
            }).encode())
        }
        val scenes=JSONArray()
        db.sceneDao().getAll().first().forEach { scene ->
            scenes.put(JSONArray(listOf(scene.name,db.audioDao().getByFilePath(scene.audioFilePath)?.token().orEmpty(),
                scene.bgColorIndex,scene.binauralPresetName,scene.timerMinutes,scene.noiseType,
                scene.spatialMode,scene.visualizerEnabled)))
        }
        out.put("sounds",sounds.put("scenes",scenes))
    }
    if("library" in groups) {
        val bookmarks=JSONArray()
        db.bookmarkDao().forBackup().forEach { m ->
            db.audioDao().getById(m.audioId)?.let { a -> bookmarks.put(JSONArray(listOf(a.token(),m.name,m.positionMs))) }
        }
        val lists=JSONArray()
        db.playlistDao().getAllPlaylists().first().forEach { list ->
            lists.put(JSONArray(listOf(list.name,JSONArray(db.playlistDao().getPlaylistAudios(list.id).first().map { it.token() }))))
        }
        out.put("library",JSONObject().put("favorites",JSONArray(db.audioDao().getFavorites().first().map { it.token() }))
            .put("lists",lists).put("bookmarks",bookmarks).put("clips",prefs.getString("clips","[]")))
    }
    return out
}

internal fun parseArchive(bytes:ByteArray):JSONObject {
    require(bytes.size in 1..MAX_BACKUP)
    val data=JSONObject(bytes.toString(Charsets.UTF_8))
    require(data.getInt("nacre")==1 && groups.any { data.has(it) })
    groups.filter { it != "sleep" && data.has(it) }.forEach {
        require(data.optJSONObject(it) != null)
    }
    data.optJSONObject("profiles")?.let { profiles ->
        profiles.keysList().forEach { key -> require(key.startsWith("device:"));checkProfile(profiles.getString(key)) }
    }
    if(data.has("sleep")) marks(data.getString("sleep"))
    data.optJSONObject("library")?.let { marks(it.getString("clips")) }
    data.optJSONObject("sounds")?.let { sounds ->
        sounds.keysList().filterNot { it=="scenes" }.forEach {
            require(it=="draft" || it.startsWith("mix:"))
            SoundPlan.decode(sounds.getString(it))
        }
    }
    return data
}

private data class Preview(val data:JSONObject,val added:Int,val conflicts:Int,val missing:Int)

private suspend fun Studio.merge(data:JSONObject,chosen:Set<String>,apply:Boolean):Preview {
    val lookup=db.audioDao().forBackup().groupBy { it.token() }.mapValues { it.value.singleOrNull() }
    val ambient=settings.getAmbientAudios().first()
    val edit=prefs.edit()
    val theme=style().edit()
    var added=0
    var conflicts=0
    var missing=0
    fun insert(key:String,v:String) {
        if(prefs.contains(key)) conflicts++ else { edit.putString(key,v);added++ }
    }
    if ("appearance" in chosen) data.optJSONObject("appearance")?.let { a ->
        if (a.has("ui_style") || a.has("ui_soft")) {
            val style = if (a.has("ui_style")) ThemeStyle.valueOf(a.getString("ui_style"))
                else ThemeStyle.restore(null, a.getBoolean("ui_soft"))
            theme.putString("ui_style", style.name).putBoolean("ui_soft", style == ThemeStyle.PEARL)
            added++
        }
        a.keysList().forEach { k ->
            when(k) {
                "asmr","music" -> {
                    val raw=a.getString(k)
                    require(raw.length<128 && raw.all { it.isDigit() || it in "!," })
                    insert(k,raw)
                }
                "pure" -> {
                    val value=a.getString(k)
                    require(value=="follow" || value.toIntOrNull() in 0..12)
                    insert(k,value)
                }
                "lyricsEntry" -> {
                    val value=a.getString(k)
                    require(value in setOf("both","swipe","tap"))
                    insert(k,value)
                }
                "awakePages" -> {
                    val value = a.getInt(k)
                    val independent = a.optBoolean("awakeIndependent", false)
                    require(value in 0..(if (independent) 31 else 15))
                    if (!prefs.contains(k)) {
                        edit.putInt(k,restoreAwake(value, independent)).putBoolean("awakeIndependent", true)
                        added++
                    } else conflicts++
                }
                "collapseSeconds" -> {
                    val value=a.getInt(k)
                    require(value in listOf(0,2,3,5,10))
                    if (!prefs.contains(k)) {edit.putInt(k,value);added++} else conflicts++
                }
                "doubleTap" -> if (!prefs.contains(k)) {edit.putBoolean(k,a.getBoolean(k));added++} else conflicts++
                "ui_style", "ui_soft" -> Unit
                in styleKeys -> {
                    if(style().contains(k)) conflicts++
                    else {
                        if(k in glassRanges) theme.putInt(k,a.getInt(k).coerceIn(glassRanges.getValue(k)))
                        else if(k in com.asmrhelper.ui.theme.PlaybackOptions.ranges) theme.putInt(k,a.getInt(k).coerceIn(com.asmrhelper.ui.theme.PlaybackOptions.ranges.getValue(k)))
                        else if(k=="soft_accent" || k=="spectrum_style") theme.putInt(k,a.getInt(k)) else theme.putBoolean(k,a.getBoolean(k))
                        added++
                    }
                }
            }
        }
    }
    if ("sleep" in chosen && data.has("sleep")) insert("night",data.getString("sleep"))
    if ("profiles" in chosen) data.optJSONObject("profiles")?.let { d ->
        d.keysList().forEach { k -> insert(k,checkProfile(d.getString(k)).put("auto",false).toString()) }
    }
    if ("sounds" in chosen) data.optJSONObject("sounds")?.let { sounds ->
        sounds.keysList().filterNot { it=="scenes" }.forEach { key ->
            val item=SoundPlan.decode(sounds.getString(key))
            val layers=item.tracks.mapNotNull { layer ->
                val match=AmbientSource.BUILT_IN.find { it.sourcePath==layer.path }?.sourcePath
                    ?: ambient.singleOrNull { File(it).name==layer.path }
                if(match==null) {missing++;null} else layer.copy(path=match)
            }
            insert(key,item.copy(tracks=layers).encode())
        }
        val names=db.sceneDao().getAll().first().mapTo(mutableSetOf()){it.name}
        val scenes=sounds.getJSONArray("scenes")
        for(i in 0 until scenes.length()) {
            val a=scenes.getJSONArray(i)
            if(!names.add(a.getString(0))) {conflicts++;continue}
            val audio=lookup[a.getString(1)]
            if(audio==null && a.getString(1).isNotBlank()) missing++
            val scene=SceneEntity(name=a.getString(0),audioFilePath=audio?.takeIf { it.sourceId.isEmpty() }?.filePath.orEmpty(),
                bgColorIndex=a.getInt(2).coerceIn(0,12),binauralPresetName=a.getString(3),
                timerMinutes=a.getInt(4).coerceIn(0,1440),noiseType=a.getString(5),spatialMode=a.getString(6),visualizerEnabled=a.getBoolean(7))
            if(apply) db.sceneDao().insert(scene)
            added++
        }
    }
    if ("library" in chosen) data.optJSONObject("library")?.let { lib ->
        val old=marks(prefs.getString("clips","[]")!!)
        val clips=marks(lib.getString("clips")).filter { it.end>it.start }
        val merged=(old+clips).distinctBy { Triple(it.song,it.start,it.end) }
        added+=merged.size-old.size
        conflicts+=old.size+clips.size-merged.size
        missing+=clips.count { lookup[it.song]==null }
        edit.putString("clips",encodeMarks(merged))
        lib.getJSONArray("favorites").values().forEach { key ->
            val a=lookup[key]
            if(a==null) missing++ else if(a.isFavorite) conflicts++ else {
                if(apply) db.audioDao().update(a.copy(isFavorite=true))
                added++
            }
        }
        val existing=db.bookmarkDao().forBackup().mapTo(mutableSetOf()) { Triple(it.audioId,it.name,it.positionMs) }
        val marks=lib.getJSONArray("bookmarks")
        for(i in 0 until marks.length()) {
            val m=marks.getJSONArray(i)
            val id=lookup[m.getString(0)]?.id
            if(id==null) {missing++;continue}
            val pos=m.getLong(2).coerceAtLeast(0)
            if(!existing.add(Triple(id,m.getString(1),pos))) {conflicts++;continue}
            if(apply) db.bookmarkDao().insert(BookmarkEntity(audioId=id,name=m.getString(1),positionMs=pos))
            added++
        }
        val names=db.playlistDao().getAllPlaylists().first().mapTo(mutableSetOf()){it.name}
        val lists=lib.getJSONArray("lists")
        for(i in 0 until lists.length()) {
            val list=lists.getJSONArray(i)
            val name=list.getString(0)
            if(!names.add(name)){conflicts++;continue}
            val id=if(apply) db.playlistDao().insertPlaylist(PlaylistEntity(name=name)) else 0L
            list.getJSONArray(1).values().forEach { key ->
                val audio=lookup[key]
                if(audio==null) missing++ else if(apply) db.playlistDao().addAudioToPlaylist(PlaylistAudioCrossRef(id,audio.id))
            }
            added++
        }
    }
    if(apply) { check(edit.commit());check(theme.commit()) }
    return Preview(data,added,conflicts,missing)
}

private fun Studio.readBackup(uri:Uri):JSONObject {
    val bytes=context.contentResolver.openInputStream(uri)!!.use { stream ->
        val result=java.io.ByteArrayOutputStream()
        val buffer=ByteArray(8192)
        while(true) {
            val n=stream.read(buffer)
            if(n<=0) break
            require(result.size()+n<=MAX_BACKUP)
            result.write(buffer,0,n)
        }
        result.toByteArray()
    }
    return parseArchive(bytes)
}

@Composable internal fun BackupPanel(s:Studio) {
    val labels=listOf(tr("布局与主题","Layout and theme"),tr("混音、场景与时间轴","Mixes, scenes and cues"),
        tr("本地收藏、歌单、书签与片段","Local favorites, playlists and clips"),tr("设备音效","Device profiles"),tr("睡前续听记录","Sleep resume points"))
    var chosen by remember { mutableStateOf(groups.dropLast(1).toSet()) }
    var busy by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<Preview?>(null) }
    var status by remember { mutableStateOf("") }
    val error=tr("文件无效、超过 8 MB 或无法访问。请检查后重试。","Invalid, inaccessible or over 8 MB. Please check the file.")
    val saved=tr("已导出","Exported")
    val imported=tr("已合并。请重新打开应用以加载全部设置。","Merged. Restart to reload all preferences.")
    fun run(block:suspend ()->Unit) {
        if(busy)return
        busy=true
        status=""
        s.scope.launch {
            try {block()} catch(e:Exception) {status=error} finally {busy=false}
        }
    }
    val exporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if(uri!=null) run {
            withContext(Dispatchers.IO) {
                val bytes=s.export(chosen).toString().toByteArray()
                require(bytes.size<=MAX_BACKUP)
                s.context.contentResolver.openOutputStream(uri,"wt")!!.use { it.write(bytes) }
            }
            status=saved
        }
    }
    val reader=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) run {preview=withContext(Dispatchers.IO) { s.merge(s.readBackup(uri),chosen,false) }}
    }
    Hint(tr("明文 JSON，不含登录信息、缓存、图片和音频原文件。请妥善保管。","Plain JSON. No credentials, cache or media files. Store privately."))
    Group {
        groups.forEachIndexed { i,key ->
            Option(labels[i],key in chosen) { if(!busy) { preview=null;chosen=if(it) chosen+key else chosen-key } }
        }
    }
    AppButton({exporter.launch("NACRE-${com.asmrhelper.BuildConfig.VERSION_NAME}.json")},Modifier.fillMaxWidth(),enabled=!busy&&chosen.isNotEmpty()) {Text(tr("导出所选项目","Export selected"))}
    TextButton({preview=null;reader.launch(arrayOf("application/json","text/plain","application/octet-stream"))},enabled=!busy&&chosen.isNotEmpty()) {Text(tr("导入并预览","Preview import"))}
    if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if(status.isNotBlank()) Hint(status)
    preview?.let { result ->
        Group {
            Text(tr("新增 ","New ")+result.added+tr("  ·  重复 ","  ·  Conflicts ")+result.conflicts+tr("  ·  未匹配 ","  ·  Missing ")+result.missing,color=TextPrimary)
            Hint(tr("重名保留本机，所选界面风格随备份切换。缺失的文件跳过，片段可重新关联。设备自动切换需重新开启。","Keep local conflicts. Selected style follows the archive. Missing media skipped. Relink clips and re-enable automatic profiles manually."))
            TextButton({run {
                withContext(Dispatchers.IO) {
                    val snapshot=File(s.context.filesDir,"before-migration.json")
                    snapshot.writeText(s.export(chosen).toString())
                    s.db.withTransaction { s.merge(result.data,chosen,true) }
                }
                s.clips=marks(s.prefs.getString("clips","[]")!!)
                s.night=marks(s.prefs.getString("night","[]")!!)
                s.revision++
                preview=null
                status=imported
            }},enabled=!busy&&result.added>0) {Text(tr("确认合并","Confirm merge"))}
        }
    }
}

package com.asmrhelper.ui.settings

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmrhelper.player.NacreWallpaper
import com.asmrhelper.ui.components.AppSlider
import com.asmrhelper.ui.components.AppSwitch
import com.asmrhelper.ui.studio.tr
import com.asmrhelper.ui.theme.*

@Composable
internal fun WallpaperOptions(visibleInfo:Boolean,privateMode:Boolean) {
    val context=LocalContext.current
    val prefs=remember(context) { context.getSharedPreferences("asmr_settings",Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("wall_follow",false)) }
    var image by remember { mutableStateOf(prefs.getString("wall_photo",null)) }
    var dim by remember { mutableFloatStateOf(prefs.getInt("wall_dim",30).toFloat()) }
    val failure=tr("无法打开，请检查系统壁纸支持或图片权限","Check wallpaper support or image permissions")
    fun savePhoto(uri:Uri?) {
        val previous=image
        image=uri?.toString()
        prefs.edit().putString("wall_photo",image).apply()
        if (previous!=null && previous!=image) runCatching {
            context.contentResolver.releasePersistableUriPermission(Uri.parse(previous),Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    val choose=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri!=null) runCatching {
            context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            savePhoto(uri)
        }.onFailure { Toast.makeText(context,failure,Toast.LENGTH_SHORT).show() }
    }
    @Composable fun action(label:String, tap:()->Unit) {
        HorizontalDivider(Modifier.padding(start=16.dp),thickness=.5.dp,color=TextPrimary.copy(.13f))
        Row(Modifier.fillMaxWidth().clickable(onClick=tap).heightIn(min=50.dp)
            .padding(horizontal=16.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(label,Modifier.weight(1f),color=TextPrimary,fontSize=16.sp)
            Icon(Icons.Filled.ChevronRight,null,tint=TextSecondary)
        }
    }
    HorizontalDivider(Modifier.padding(start=16.dp),thickness=.5.dp,color=TextPrimary.copy(.13f))
    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(tr("锁屏背景跟随封面","Use album art on lock screen"),fontSize=16.sp,color=TextPrimary)
            Text(if(privateMode) tr("隐私模式下仅显示底图","Privacy mode hides artwork")
                else if (visibleInfo) tr("仅在播放时切换，暂停后恢复底图","Return to the base image when paused")
                else tr("先开启上方的锁屏界面展示","Enable lock screen visibility first"),
                color=TextSecondary,fontSize=12.sp)
        }
        AppSwitch(enabled && visibleInfo,if (!visibleInfo) null else { value ->
            enabled=value
            prefs.edit().putBoolean("wall_follow",value).apply()
        })
    }
    action(if(image==null) tr("选择锁屏底图","Choose base image") else tr("更换锁屏底图","Change base image")) {
        choose.launch(arrayOf("image/*"))
    }
    if (image!=null) action(tr("恢复默认底图","Reset base image")) { savePhoto(null) }
    Column(Modifier.padding(horizontal=16.dp,vertical=8.dp)) {
        Text(tr("背景压暗","Dimming")+"  "+dim.toInt()+"%",color=TextPrimary)
        AppSlider(dim,{dim=it},valueRange=0f..80f,
            onValueChangeFinished={prefs.edit().putInt("wall_dim",dim.toInt()).apply()})
    }
    action(tr("锁屏预览与应用","Preview and apply wallpaper")) {
        val intent=Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,ComponentName(context,NacreWallpaper::class.java))
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching { context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }
                .onFailure { Toast.makeText(context,failure,Toast.LENGTH_LONG).show() }
        }
    }
    Text(tr("首次需在系统中应用 NACRE 动态壁纸。部分手机会同时更换桌面。关闭跟随仅恢复底图，换回原壁纸请在系统中选择。",
        "Apply the NACRE live wallpaper in system settings. Some devices change both screens. Turning off album art keeps the base image. Restore your previous wallpaper in system settings."),
        Modifier.padding(start=16.dp,end=16.dp,bottom=16.dp),fontSize=12.sp,lineHeight=17.sp,color=TextSecondary)
}

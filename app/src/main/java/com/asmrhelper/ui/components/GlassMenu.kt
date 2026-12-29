package com.asmrhelper.ui.components
import androidx.compose.foundation.gestures.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import com.asmrhelper.R
import com.asmrhelper.domain.model.PlaybackBackgroundMode
import com.asmrhelper.ui.studio.tr
import com.asmrhelper.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PageHeader(
    title:@Composable ()->Unit, colors:TopAppBarColors,
    navigationIcon:@Composable ()->Unit = {}, actions:@Composable RowScope.()->Unit = {}
) {
    if (Ios) CenterAlignedTopAppBar(
        title={ ProvideTextStyle(MaterialTheme.typography.titleMedium.copy(
            fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold)) { title() } },
        navigationIcon={ Box(Modifier.padding(start=10.dp).iosGlass(26.dp)) { navigationIcon() } },
        actions=actions,colors=colors)
    else TopAppBar(title=title,navigationIcon=navigationIcon,actions=actions,colors=colors)
}

@Composable
internal fun InterfacePicker() {
    val prefs = glassPrefs
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
        Text(tr("界面风格","Interface"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Spacer(Modifier.height(10.dp))
        Options(listOf("Android","iOS"),if (Ios) 1 else 0) { prefs.enable(it==1) }
    }
}

@Composable
private fun Options(labels:List<String>,selected:Int,choose:(Int)->Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
        .background(TextPrimary.copy(.085f)).padding(4.dp)) {
        labels.forEachIndexed { index,label ->
            val active = index==selected
            Box(Modifier.weight(1f).heightIn(min=42.dp).clip(RoundedCornerShape(22.dp))
                .then(if (!active) Modifier else if (Ios) Modifier.iosGlass(22.dp,main=true)
                    else Modifier.background(DarkSurface))
                .selectable(active,role=Role.RadioButton) { choose(index) }.padding(4.dp),
                contentAlignment=Alignment.Center) {
                Text(label,color=if (active) TextPrimary else TextSecondary,fontSize=13.sp,
                    fontWeight=if(active) androidx.compose.ui.text.font.FontWeight.Bold else null)
            }
        }
    }
}

@Composable
internal fun PlayerMenuWindow(close:()->Unit, asmr:Boolean=false, content:@Composable ()->Unit) {
    val exit = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val reduce = LowMotion
    val dismiss: () -> Unit = {
        if (reduce) close()
        else if (!exit.isRunning) scope.launch {
            exit.animateTo(0f, tween(135))
            close()
        }
    }
    AppWindow(dismiss, DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        com.asmrhelper.ui.studio.KeepScreenOn(com.asmrhelper.ui.studio.LocalDialogAwake.current)
        val conf = androidx.compose.ui.platform.LocalConfiguration.current
        val scroll = rememberScrollState()
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp),contentAlignment=Alignment.TopEnd) {
            Box(Modifier.matchParentSize().clickable(remember { MutableInteractionSource() },null,onClick=dismiss))
            CompositionLocalProvider(LocalAppColors provides LocalThemeColors.current,
                LocalAccentColor provides LocalThemeAccent.current,
                LocalContentColor provides LocalThemeColors.current.textPrimary) {
                val scrollInk = TextPrimary.copy(.33f)
                // Short ASMR menu needs less width. For MUSIC split the area reduction
                // across both axes to keep the shortcut grid legible.
                val expandedText = conf.fontScale > 1.25f
                val fraction = when { expandedText -> .93f; asmr -> .62f; else -> .76f }
                val limit = when { expandedText -> 374.dp; asmr -> 250.dp; else -> 306.dp }
                Column(Modifier.fillMaxWidth(fraction).wrapContentWidth(Alignment.End).widthIn(max=limit).fillMaxWidth()
                    .heightIn(max=(conf.screenHeightDp * (if (asmr || expandedText) .84f else .69f)).dp)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(.94f,.03f)
                        alpha = exit.value
                        scaleX = .88f + exit.value * .12f
                        scaleY = .82f + exit.value * .18f
                    }.iosEntrance(corner=true).iosGlass(27.dp,opaque=true)
                    .drawWithContent {
                        drawContent()
                        if (scroll.maxValue in 1 until Int.MAX_VALUE) {
                            val track = (size.height-44.dp.toPx()).coerceAtLeast(1f)
                            val h = (track*size.height/(size.height+scroll.maxValue)).coerceIn(minOf(track,18.dp.toPx()),track)
                            val y = 22.dp.toPx()+(track-h)*scroll.value/scroll.maxValue
                            drawRoundRect(scrollInk,androidx.compose.ui.geometry.Offset(size.width-6.dp.toPx(),y),
                                androidx.compose.ui.geometry.Size(2.5.dp.toPx(),h),androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                        }
                    }.verticalScroll(scroll).padding(horizontal=16.dp,vertical=10.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun BackgroundRow(label: String, active: Boolean, choose: () -> Unit) {
    TextButton(onClick = choose, modifier = Modifier.fillMaxWidth().semantics { selected = active }) {
        Text(
            text = if (active) "▶ $label" else label,
            color = if (active) LocalAccentColor.current else TextSecondary,
            fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ScenePicker(onSelect: () -> Unit = {}) {
    val look = LocalAppearance.current
    BackgroundRow(tr("主题", "Theme"), look.musicBase && look.glass.background == 0) {
        look.glass.scene(0)
        look.musicDefault(true)
        onSelect()
    }
    BackgroundRow(tr("流光", "Glow"), look.musicBase && look.glass.background == 1) {
        look.glass.scene(1)
        look.musicDefault(true)
        onSelect()
    }
}

@Composable
internal fun MusicBackgroundRows(
    current: PlaybackBackgroundMode,
    select: (PlaybackBackgroundMode) -> Unit,
    close: () -> Unit,
    openGallery: () -> Unit
) {
    val look = LocalAppearance.current
    val base = Styled && look.musicBase
    if (Ios) ScenePicker(close)
    else if (Styled) BackgroundRow(stringResource(R.string.ui_base), base) {
        look.musicDefault(true)
        close()
    }
    listOf(
        PlaybackBackgroundMode.BLURRED_COVER to R.string.bg_blurred_cover,
        PlaybackBackgroundMode.FOLIA_DUOTONE to R.string.bg_folia_duotone,
        PlaybackBackgroundMode.SYSTEM_SOLID to R.string.bg_system_solid,
        PlaybackBackgroundMode.CUSTOM_IMAGE to R.string.bg_custom_image
    ).forEach { (mode, label) ->
        BackgroundRow(stringResource(label), !base && current == mode) {
            look.musicDefault(false)
            select(mode)
            close()
            if (mode == PlaybackBackgroundMode.CUSTOM_IMAGE) openGallery()
        }
    }
}

// The sample is the only extra lens in the editor. Its texture is the size of
// this swatch and is released when the sheet leaves composition.
@Composable
private fun MaterialSample() {
    val layer=if(!LocalSimpleGlass.current) rememberGraphicsLayer() else null
    var x by remember { mutableFloatStateOf(.62f) }
    val accent=LocalThemeAccent.current
    BoxWithConstraints(Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(19.dp))) {
        val width=with(androidx.compose.ui.platform.LocalDensity.current) {
            (maxWidth-62.dp).toPx().coerceAtLeast(1f)
        }
        Box(Modifier.fillMaxSize().drawWithContent {
            if (layer==null) drawContent()
            else {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            }
        }.background(Brush.linearGradient(listOf(Color(0xFF1D2A55),accent,Color(0xFFFFAA86)))),
            contentAlignment=Alignment.Center) {
            Text("N  A  C  R  E",fontSize=24.sp,color=Color.White)
        }
        Box(Modifier.offset { IntOffset((width*x).toInt(),5.dp.roundToPx()) }.size(62.dp)
            .iosGlass(32.dp,main=true,source=layer,localSample=true)
            .draggable(rememberDraggableState { x=(x+it/width).coerceIn(0f,1f) }, Orientation.Horizontal))
    }
}

@Composable
internal fun GlassEditor(close:()->Unit) {
    val prefs=glassPrefs
    DisposableEffect(prefs) { onDispose { prefs.persist() } }
    FrostedAlertDialog(onDismissRequest=close,sheet=true,scroll=true,
        title={Text(tr("玻璃与材质","Glass & material"),color=TextPrimary)},
        confirmButton={ TextButton(close) { Text(tr("完成","Done")) } },
        text={
            Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
                val v=prefs.material
                MaterialSample()
                Options(listOf(tr("标准","Normal"),tr("通透","Clear"),tr("磨砂","Frost"),tr("水晶","Crystal")),
                    GlassSettings.presets.indexOf(v)) { prefs.adjust(GlassSettings.presets[it]);prefs.persist() }
                @Composable fun param(label:String,n:Int,limit:Int=200,change:(Int)->GlassSettings) {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text(label,color=TextPrimary);Text("$n%",color=TextSecondary)
                    }
                    AppSlider(n.toFloat(),{prefs.adjust(change(it.toInt()))},valueRange=0f..limit.toFloat(),
                        onValueChangeFinished=prefs::persist)
                }
                param(tr("高光强度","Highlight"),v.light) { v.copy(light=it) }
                param(tr("背景模糊","Blur"),v.blur) { v.copy(blur=it) }
                param(tr("不透明度","Opacity"),v.tint) { v.copy(tint=it) }
                param(tr("折射强度","Refraction"),v.bend,250) { v.copy(bend=it) }
                @Composable fun toggle(label:String,checked:Boolean,change:(Boolean)->Unit) {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        Text(label,Modifier.weight(1f),color=TextPrimary)
                        AppSwitch(checked,change)
                    }
                }
                if (android.os.Build.VERSION.SDK_INT>=31 && !LocalSimpleGlass.current)
                    toggle(tr("弹窗背景模糊","Blur behind dialogs"),prefs.blurBehind,prefs::blur)
                toggle(tr("背景随播放流动","Animate while playing"),prefs.motion,prefs::animate)
                Text(tr("音乐播放背景","Music backdrop"),color=TextPrimary)
                ScenePicker()
            }
        })
}

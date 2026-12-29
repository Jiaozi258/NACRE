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

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import android.graphics.BitmapFactory
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.blur
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.asmrhelper.ui.settings.SettingsViewModel
import com.asmrhelper.ui.components.HypnosisBackground
import com.asmrhelper.ui.components.HypnosisBgType
import com.asmrhelper.ui.play.folia.AudioReactiveBackground
import coil.compose.AsyncImage

@Composable internal fun tr(zh: String, en: String) =
    if (LocalConfiguration.current.locales[0].language == "zh") zh else en

@Composable internal fun Panel.title() = when(this) {
    Panel.BOOKS -> tr("喜马拉雅听书", "Ximalaya")
    Panel.PURE -> tr("纯净模式","Pure mode")
    Panel.BACKDROP -> tr("纯净模式背景","Pure mode background")
    Panel.LAYOUT -> tr("编辑布局","Edit layout")
    Panel.MIX -> tr("多轨混音","Layer mixer")
    Panel.TIMER -> tr("声音时间轴","Sound timeline")
    Panel.RANDOM -> tr("声音盲盒","Sound shuffle")
    Panel.CLIP -> tr("片段收藏","Saved clips")
    Panel.NIGHT -> tr("睡前续听","Resume last night")
    Panel.DEVICE -> tr("设备配置","Output profiles")
    Panel.BACKUP -> tr("备份与迁移","Backup and migration")
}
@Composable internal fun Link(label: String, detail: String = "", action: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = action).heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = TextPrimary, fontSize = 15.sp)
        if (detail.isNotEmpty()) Text(detail, Modifier.widthIn(max = 132.dp), color = TextSecondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Icon(Icons.Filled.ChevronRight, null, Modifier.size(20.dp), tint = LocalAccentColor.current)
    }
}
@Composable internal fun Entry(panel: Panel, close: () -> Unit = {}) {
    val studio = LocalStudio.current
    Link(panel.title()) { close(); studio.panel = panel }
}
@Composable internal fun Group(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp).panel()
        .then(if (Ios || Illustrated) Modifier else Modifier.background(DarkSurface,RoundedCornerShape(22.dp))).padding(15.dp), content = content)
}
@Composable internal fun Hint(text: String) {
    Text(text, color = TextSecondary, fontSize = 13.sp, lineHeight = 20.sp, modifier = Modifier.padding(vertical = 6.dp))
}
@Composable internal fun Option(name: String, checked: Boolean, change: (Boolean)->Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), color = TextPrimary, fontSize = 14.sp)
        AppSwitch(checked,change)
    }
}
@Composable internal fun Line(label: String, value: Int, min: Int, max: Int, suffix: String = "", step: Int = 1, set: (Int)->Unit) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label,color=TextSecondary,fontSize=13.sp)
        Text(value.toString()+suffix,color=LocalAccentColor.current,fontSize=13.sp)
    }
    AppSlider(value.coerceIn(min,max).toFloat(), { set(it.toInt()) }, valueRange=min.toFloat()..max.toFloat(),
        steps=if (step > 1) ((max-min)/step-1).coerceAtLeast(0) else 0)
}

@Composable internal fun Modifier.pureGesture(single: (() -> Unit)? = null): Modifier {
    val studio = LocalStudio.current
    val tap by rememberUpdatedState(single)
    return if (!studio.gesture && single == null) this else pointerInput(studio.gesture) {
        detectTapGestures(onDoubleTap = if (studio.gesture) ({ studio.panel = Panel.PURE }) else null,
            onTap = { tap?.invoke() })
    }
}

@Composable internal fun StudioHost(s: Studio) {
    DeviceWatcher(s)
    LaunchedEffect(s.player.books.openRequested) {
        if (s.player.books.openRequested) s.panel = Panel.BOOKS
    }
    val panel = s.panel ?: return
    if (panel == Panel.BOOKS) {
        XimaShelf(s)
        return
    }
    if (panel == Panel.PURE) {
        PureWindow(s)
        return
    }
    Dialog(onDismissRequest = { s.panel = null }, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        if (panel == Panel.LAYOUT || panel == Panel.BACKDROP) EditorWindow()
        key(panel) {
            Column(Modifier.fillMaxSize().pageBackground().safeDrawingPadding().imePadding()) {
                Row(Modifier.fillMaxWidth().padding(10.dp),verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { s.panel = null }) {
                        Icon(Icons.Filled.Close,stringResource(R.string.common_close),tint=TextPrimary)
                    }
                    Text(panel.title(),Modifier.weight(1f),color=TextPrimary,fontSize=21.sp,fontWeight=FontWeight.SemiBold)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=21.dp,vertical=6.dp)) {
                    when(panel) {
                        Panel.BACKDROP -> BackdropEditor(s)
                        Panel.LAYOUT -> LayoutEditor(s)
                        Panel.MIX, Panel.RANDOM -> MixPanel(s,panel == Panel.RANDOM)
                        Panel.TIMER -> PlanPanel(s)
                        Panel.CLIP, Panel.NIGHT -> MarkPanel(s,panel == Panel.NIGHT)
                        Panel.DEVICE -> DevicePanel(s)
                        Panel.BACKUP -> BackupPanel(s)
                        else -> Unit
                    }
                    Spacer(Modifier.height(38.dp))
                }
            }
        }
    }
}

// Paint into system bar and cutout areas. Only the editor controls consume safe insets.
@Suppress("DEPRECATION")
@Composable internal fun EditorWindow() {
    val view = LocalView.current
    val light = DarkBackground.luminance() > 0.5f
    DisposableEffect(view, light) {
        val window = (view.parent as? DialogWindowProvider)?.window
        window?.apply {
            WindowCompat.setDecorFitsSystemWindows(this, false)
            setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
            statusBarColor = android.graphics.Color.TRANSPARENT
            navigationBarColor = android.graphics.Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= 28) {
                attributes = attributes.apply {
                    layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= 30)
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            if (Build.VERSION.SDK_INT >= 29) {
                isStatusBarContrastEnforced = false
                isNavigationBarContrastEnforced = false
            }
            WindowCompat.getInsetsController(this, view).apply {
                isAppearanceLightStatusBars = light
                isAppearanceLightNavigationBars = light
            }
        }
        onDispose { }
    }
}

@Composable
private fun PureWindow(s: Studio) {
    var exiting by remember { mutableStateOf(false) }
    val close = { exiting = true }
    Dialog(onDismissRequest = close, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false
    )) {
        EditorWindow()
        KeepScreenOn(AwakePage.PURE.enabled(s.awakePages))
        val view = LocalView.current
        DisposableEffect(view) {
            (view.parent as? DialogWindowProvider)?.window?.let { window ->
                // The player remains visible through our fade. Avoid a second OS fade and dim layer.
                window.setWindowAnimations(0)
                window.setDimAmount(0f)
                val bars = WindowCompat.getInsetsController(window, view)
                bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                bars.hide(WindowInsetsCompat.Type.systemBars())
            }
            onDispose { }
        }
        val quiet = LowMotion
        val amount = remember { Animatable(0f) }
        var prepared by remember { mutableStateOf(false) }
        val hint = stringResource(R.string.pure_hint)
        val showHint = remember { !s.pureHintSeen }
        var hintVisible by remember { mutableStateOf(false) }
        // Keep the dialog alive until exit completes. Back or a second double tap reverses entry.
        LaunchedEffect(exiting, prepared, quiet) {
            if (exiting) {
                if (!quiet && amount.value > 0f) amount.animateTo(0f, tween(190, easing = FastOutLinearInEasing))
                if (s.panel == Panel.PURE) s.panel = null
            } else if (prepared) {
                if (quiet) amount.snapTo(1f)
                else amount.animateTo(1f, tween(330, easing = LinearOutSlowInEasing))
                if (showHint) {
                    s.pureHintSeen = true
                    hintVisible = true
                    delay(2250)
                    hintVisible = false
                }
            }
        }
        val hintAlpha by animateFloatAsState(if (hintVisible) 1f else 0f,
            if (quiet) snap() else tween(170), label = "pure hint")
        val exitLabel = stringResource(R.string.common_close)
        Box(Modifier.fillMaxSize()
            .semantics { onClick(exitLabel) { close(); true } }
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { close() }) }
            .graphicsLayer { alpha = amount.value }) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                scaleX = if (quiet) 1f else 1f + .018f * (1f - amount.value)
                scaleY = scaleX
            }) { PureBackdrop(s) { prepared = true } }
            if (hintVisible || hintAlpha > 0f) {
                Text(hint, color = Color.White, fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 44.dp)
                        .graphicsLayer { alpha = hintAlpha }
                        .background(Color.Black.copy(alpha = .56f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 15.dp, vertical = 7.dp))
            }
        }
    }
}

@Composable private fun PureBackdrop(s: Studio, ready: () -> Unit) {
    val state by s.vm.uiState.collectAsStateWithLifecycle()
    val mode by s.vm.playbackMode.collectAsStateWithLifecycle()
    val bg by s.vm.backgroundMode.collectAsStateWithLifecycle()
    val blur by s.vm.blurBackgroundImage.collectAsStateWithLifecycle()
    val contrast by s.vm.backgroundContrastMode.collectAsStateWithLifecycle()
    val audio = state.playerState.currentAudio
    val custom = s.pureMode
    val palette = SettingsViewModel.bgColorOptions
    val photo = remember(custom) { File(s.context.filesDir, "pure-background").takeIf { it.isFile } }
    val chosen = custom.toIntOrNull()?.let { palette.getOrNull(it) }
    val usePhoto = custom == "photo" && photo != null
    val music = mode == PlaybackMode.MUSIC.ordinal
    val followImage = !music && !state.hypnosisEnabled && state.backgroundImagePath != null
    val waiting = chosen == null && (usePhoto || followImage)
    LaunchedEffect(waiting) {
        // Wait for local artwork so a cold image cache does not cause a black flash.
        if (waiting) delay(550)
        ready()
    }
    val fallback = palette.getOrElse(state.backgroundColorIndex) { palette.first() }
    Box(Modifier.fillMaxSize().background(fallback.brush)) {
        when {
            chosen != null -> Box(Modifier.fillMaxSize().background(chosen.brush))
            usePhoto -> AsyncImage(
                model = remember(photo) { coil.request.ImageRequest.Builder(s.context).data(photo)
                    .memoryCacheKey("pure-" + photo?.lastModified()).build() }, contentDescription = null,
                onSuccess = { ready() }, onError = { ready() },
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            mode == PlaybackMode.MUSIC.ordinal -> AudioReactiveBackground(
                audio?.coverUrl,s.vm,Modifier.fillMaxSize(),bg,s.vm.visualizerEnabled.collectAsStateWithLifecycle().value && LocalAppearance.current.motion["music_layer"] < 2,contrast,
                audio?.filePath?.takeUnless { it.startsWith("http") }, state.backgroundImagePath,blurCustomImage = blur, motionActive = !Ios || state.playerState.isPlaying)
            state.hypnosisEnabled -> HypnosisBackground(HypnosisBgType.fromIndex(state.hypnosisBgType),Modifier.fillMaxSize())
            state.backgroundImagePath != null -> AsyncImage(model=state.backgroundImagePath,contentDescription=null,
                onSuccess = { ready() }, onError = { ready() },
                contentScale=ContentScale.Crop,modifier=Modifier.fillMaxSize().then(if(blur) Modifier.blur(40.dp) else Modifier))
            Styled && LocalAppearance.current.asmrBase -> Box(Modifier.fillMaxSize().sceneBackdrop(water = true))
            else -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun BackdropEditor(s: Studio) {
    val photo = File(s.context.filesDir,"pure-background")
    val failed = tr("无法读取图片，已保留原设置","Unable to load image. Previous setting kept.")
    var saving by remember { mutableStateOf(false) }
    fun choose(mode: String) { s.pureMode=mode; s.write("pure",mode) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) s.scope.launch {
            saving = true
            val ok = withContext(Dispatchers.IO) {
                val tmp=File(photo.parentFile,"pure.tmp")
                runCatching {
                    s.context.contentResolver.openInputStream(uri)!!.use { input ->
                        tmp.outputStream().use { output -> input.copyTo(output) }
                    }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds=true }
                    BitmapFactory.decodeFile(tmp.path,bounds)
                    require(bounds.outWidth>0 && bounds.outHeight>0)
                    check(tmp.renameTo(photo))
                }.onFailure { tmp.delete() }.isSuccess
            }
            saving = false
            if (ok) choose("photo") else Toast.makeText(s.context,failed,Toast.LENGTH_LONG).show()
        }
    }
    Hint(tr("仅用于纯净模式，不改变播放页背景。双击或按返回退出。","Applies only in pure mode. Double-tap or go back to exit."))
    Group {
        Option(tr("双击播放页空白处进入","Double-tap empty space to enter"),s.gesture) {
            s.gesture=it; s.prefs.edit().putBoolean("doubleTap",it).apply()
        }
        Link(tr("跟随当前播放背景","Follow playback"),if(s.pureMode=="follow") "✓" else "") { choose("follow") }
        if(photo.isFile) {
            key(s.revision) {
                AsyncImage(model=coil.request.ImageRequest.Builder(s.context).data(photo).memoryCacheKey("pure-preview-"+photo.lastModified()).build(),
                    contentDescription=null,contentScale=ContentScale.Crop,modifier=Modifier.fillMaxWidth().height(148.dp)
                        .clip(RoundedCornerShape(14.dp)).clickable { choose("photo") })
            }
            Link(tr("使用这张图片","Use this image"),if(s.pureMode=="photo") "✓" else "") { choose("photo") }
        }
        TextButton(enabled=!saving,onClick={launcher.launch("image/*")}) { Text(tr("从相册选择图片","Choose from gallery")) }
    }
    Group {
        Hint(tr("纯色与渐变","Colors and gradients"))
        FlowRow {
            SettingsViewModel.bgColorOptions.forEachIndexed { index, color ->
                val label = stringResource(color.labelRes)
                Box(Modifier.size(48.dp).padding(4.dp).clip(CircleShape).background(color.brush)
                    .clickable(onClickLabel=label){ choose(index.toString()) },contentAlignment=Alignment.Center) {
                    if(s.pureMode==index.toString()) Icon(Icons.Filled.Check,label,Modifier.background(Color.Black.copy(.46f),CircleShape),tint=Color.White)
                }
            }
        }
    }
    AppButton({ s.panel = Panel.PURE }, Modifier.fillMaxWidth()) { Text(Panel.PURE.title()) }
}

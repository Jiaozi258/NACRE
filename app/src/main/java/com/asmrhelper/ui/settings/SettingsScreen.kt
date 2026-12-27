package com.asmrhelper.ui.settings
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.automirrored.filled.Subject
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.filled.*

import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.layout.heightIn
import com.asmrhelper.ui.studio.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.asmrhelper.ui.theme.*
import com.asmrhelper.ui.components.AppAlertDialog as AlertDialog
import com.asmrhelper.ui.components.AppMenu as DropdownMenu
import com.asmrhelper.ui.components.AppField as OutlinedTextField
import com.asmrhelper.ui.components.AppCard as Card
import com.asmrhelper.ui.studio.AwakePage
import com.asmrhelper.ui.components.AppSwitch as Switch
import com.asmrhelper.ui.components.AppSlider as Slider
import com.asmrhelper.ui.components.AppButton as Button
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.ui.draw.rotate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.asmrhelper.domain.music.MusicSource
import com.asmrhelper.domain.music.SourceConfig
import com.asmrhelper.R
import com.asmrhelper.domain.model.LoopMode
import com.asmrhelper.ui.components.HypnosisBgType
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.CardShape
import com.asmrhelper.ui.theme.HairlineBorder
import com.asmrhelper.ui.theme.ControlWhite
import com.asmrhelper.util.BatteryOptimizationHelper
import com.asmrhelper.util.GITHUB_URL
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.asmrhelper.ui.theme.DarkBackground
import com.asmrhelper.ui.theme.DarkSurface
import com.asmrhelper.ui.theme.DarkSurfaceVariant
import com.asmrhelper.ui.theme.ErrorRed
import com.asmrhelper.ui.theme.TextHint
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary
import com.asmrhelper.ui.theme.ThemePreset
import com.asmrhelper.util.AppFont

// ── 循环模式显示名 ────────────────────────────────────────

@StringRes
private fun LoopMode.displayNameRes(): Int = when (this) {
    LoopMode.NONE    -> R.string.settings_loop_none
    LoopMode.SINGLE  -> R.string.settings_loop_single
    LoopMode.LIST    -> R.string.settings_loop_list
    LoopMode.SHUFFLE -> R.string.settings_loop_shuffle
}

// ── 设置分类 ─────────────────────────────────────────────

private enum class SettingsCategory(
    @StringRes val labelRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector
) {
    PERSONAL(R.string.category_personal, R.string.category_personal_sub, Icons.Filled.Lock),
    ACCOUNTS(R.string.category_accounts, R.string.category_accounts_sub, Icons.Filled.Person),
    PLAYBACK(R.string.category_playback, R.string.category_playback_sub, Icons.Filled.Loop),
    APPEARANCE(R.string.category_appearance, R.string.category_appearance_sub, Icons.Filled.Palette),
    STORAGE(R.string.category_storage, R.string.category_storage_sub, Icons.Filled.Storage),
    AMBIENT(R.string.category_ambient, R.string.category_ambient_sub, Icons.Filled.MusicNote),
    LYRICS(R.string.category_lyrics, R.string.category_lyrics_sub, Icons.Filled.MusicNote),
    AUDIO_EFFECTS(R.string.category_audio_effects, R.string.category_audio_effects_sub, Icons.Filled.AutoAwesome),
    ABOUT(R.string.category_about, R.string.category_about_sub, Icons.Filled.Info),
}

// ── 入口 ──────────────────────────────────────────────────

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onNavigateToHistory: () -> Unit = {},
    onNavigateToMusicSources: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
    onBack: () -> Unit = {}
) {
    var category by remember { mutableStateOf<SettingsCategory?>(null) }
    androidx.activity.compose.BackHandler { if (category!=null) category=null else onBack() }
    when (category) {
        null -> SettingsHub(
            onOpen = { category = it },
            onNavigateToHistory = onNavigateToHistory,
            onNavigateToMusicSources = onNavigateToMusicSources,
            onBack = onBack
        )
        SettingsCategory.PERSONAL -> PersonalPreferenceScreen(onBack = { category = null }, viewModel = viewModel)
        SettingsCategory.ACCOUNTS -> AccountManagementScreen(onBack = { category = null }, viewModel = viewModel)
        SettingsCategory.PLAYBACK -> PlaybackSettingsScreen(onBack = { category = null }, viewModel = viewModel)
        SettingsCategory.APPEARANCE -> AppearanceSettingsScreen(onBack = { category = null }, viewModel = viewModel)
        SettingsCategory.STORAGE -> StorageSettingsScreen(onBack = { category = null }, viewModel = viewModel)
        SettingsCategory.AMBIENT -> AmbientSettingsScreen(onBack = { category = null }, viewModel = viewModel)
        SettingsCategory.LYRICS -> LyricsSettingsScreen(onBack = { category = null }, viewModel = viewModel)
        SettingsCategory.AUDIO_EFFECTS -> AudioEffectsSettingsScreen(onBack = { category = null }, viewModel = viewModel)
        SettingsCategory.ABOUT -> AboutSettingsScreen(onBack = { category = null })
    }
}

private data class PreferenceLink(
    val label: Int, val icon: ImageVector, val color: Color, val open: () -> Unit
)

@Composable
private fun IosSettingsHub(
    onOpen: (SettingsCategory) -> Unit, history: () -> Unit, sources: () -> Unit, back: () -> Unit
) {
    val groups = remember(onOpen,history,sources) {
        fun link(category: SettingsCategory, color: Long, icon: ImageVector = category.icon) =
            PreferenceLink(category.labelRes,icon,Color(color)) { onOpen(category) }
        listOf(
            listOf(link(SettingsCategory.ACCOUNTS,0xFF007AFF),
                link(SettingsCategory.PERSONAL,0xFF636366,Icons.Filled.Tune),
                link(SettingsCategory.APPEARANCE,0xFF5856D6)),
            listOf(link(SettingsCategory.PLAYBACK,0xFFFF375F,Icons.Filled.PlayArrow),
                link(SettingsCategory.AUDIO_EFFECTS,0xFFAF52DE,Icons.Filled.Equalizer),
                link(SettingsCategory.AMBIENT,0xFF239D64,Icons.Filled.Nature),
                link(SettingsCategory.LYRICS,0xFFFF9500,Icons.AutoMirrored.Filled.Subject)),
            listOf(PreferenceLink(R.string.music_source_settings_title,Icons.Filled.MusicNote,Color(0xFF007AFF),sources),
                PreferenceLink(R.string.history_title,Icons.Filled.History,Color(0xFF00A7BC),history),
                link(SettingsCategory.STORAGE,0xFF8E8E93)),
            listOf(link(SettingsCategory.ABOUT,0xFF636366))
        )
    }
    Column(Modifier.fillMaxSize().pageBackground().safeDrawingPadding()
        .verticalScroll(rememberScrollState()).padding(horizontal=18.dp,vertical=10.dp)) {
        IconButton(onClick=back,modifier=Modifier.size(44.dp).iosGlass(22.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack,stringResource(R.string.common_back),tint=TextPrimary)
        }
        Text(stringResource(R.string.settings_title),Modifier.padding(start=3.dp,top=10.dp,bottom=18.dp),
            fontSize=33.sp,lineHeight=40.sp,fontWeight=FontWeight.Bold,letterSpacing=(-.8).sp,color=TextPrimary)
        groups.forEach { group ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(DarkSurface.copy(.94f))) {
                group.forEachIndexed { i,link ->
                    if (i>0) HorizontalDivider(Modifier.padding(start=57.dp),thickness=.5.dp,color=TextPrimary.copy(.15f))
                    Row(Modifier.fillMaxWidth().clickable(onClick=link.open).heightIn(min=52.dp)
                        .padding(horizontal=14.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.size(30.dp).background(link.color,RoundedCornerShape(8.dp)),contentAlignment=Alignment.Center) {
                            Icon(link.icon,null,Modifier.size(20.dp),tint=Color.White)
                        }
                        Text(stringResource(link.label),Modifier.weight(1f).padding(horizontal=13.dp),
                            color=TextPrimary,fontSize=16.sp,lineHeight=21.sp)
                        Icon(Icons.Filled.ChevronRight,null,Modifier.size(20.dp),tint=TextPrimary.copy(.34f))
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}

@Composable
private fun MaterialPreferences() {
    val prefs = glassPrefs
    var editor by remember { mutableStateOf(false) }
    if (editor) com.asmrhelper.ui.components.GlassEditor { editor=false }
    Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=6.dp)
        .clip(RoundedCornerShape(17.dp)).background(DarkSurface.copy(.94f))) {
        Row(Modifier.fillMaxWidth().clickable { editor=true }.padding(16.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Text(tr("玻璃与材质","Glass & material"),Modifier.weight(1f),color=TextPrimary)
            Icon(Icons.Filled.ChevronRight,null,tint=TextSecondary)
        }
        HorizontalDivider(Modifier.padding(start=16.dp),thickness=.5.dp,color=TextPrimary.copy(.14f))
        Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=4.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Text(tr("按钮触觉反馈","Button haptics"),Modifier.weight(1f),color=TextPrimary)
            Switch(checked=prefs.feedback,onCheckedChange=prefs::haptics)
        }
    }
}

// ── 设置首页（分类入口） ──────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsHub(
    onOpen: (SettingsCategory) -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToMusicSources: () -> Unit,
    onBack: () -> Unit
) {
    if (Ios) {
        IosSettingsHub(onOpen,onNavigateToHistory,onNavigateToMusicSources,onBack)
        return
    }
    Scaffold(
        modifier = Modifier.pageBackground(),
        topBar = {
            com.asmrhelper.ui.components.PageHeader(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.common_back), tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (Ios || Illustrated) androidx.compose.ui.graphics.Color.Transparent else DarkBackground,
                    scrolledContainerColor = if (Ios || Illustrated) androidx.compose.ui.graphics.Color.Transparent else DarkBackground,
                    titleContentColor = TextPrimary
                )
            )
        },
        containerColor = if (Ios || Illustrated) androidx.compose.ui.graphics.Color.Transparent else DarkBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            if (Styled) {
                val groups = listOf(
                    R.string.ui_person to listOf(SettingsCategory.PERSONAL, SettingsCategory.APPEARANCE, SettingsCategory.ACCOUNTS),
                    R.string.ui_sound to listOf(SettingsCategory.PLAYBACK,
                        SettingsCategory.AUDIO_EFFECTS, SettingsCategory.AMBIENT, SettingsCategory.LYRICS),
                    R.string.ui_content to listOf(SettingsCategory.STORAGE, SettingsCategory.ABOUT)
                )
                groups.forEach { (title, cats) ->
                    Text(stringResource(title), Modifier.padding(start = 24.dp, top = 18.dp, bottom = 12.dp),
                        color = TextSecondary, style = MaterialTheme.typography.labelLarge)
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 4.dp).panel().padding(8.dp)) {
                        cats.forEach { cat ->
                            if (cat == SettingsCategory.ABOUT) {
                                SettingsEntryRow(Icons.Filled.MusicNote, R.string.music_source_settings_title, R.string.music_source_settings_sub, onNavigateToMusicSources)
                                SettingsEntryRow(Icons.Filled.Info, R.string.history_title, R.string.history_subtitle, onNavigateToHistory)
                            }
                            SettingsEntryRow(cat.icon, cat.labelRes, cat.subtitleRes) { onOpen(cat) }
                        }
                    }
                }
                return@Column
            }
            SettingsCategory.entries.forEach { cat ->
                SettingsEntryRow(icon = cat.icon, titleRes = cat.labelRes, subtitleRes = cat.subtitleRes) { onOpen(cat) }
                HorizontalDivider(color = DarkSurfaceVariant.copy(alpha = 0.3f), modifier = Modifier.padding(horizontal = 20.dp))
            }
            SettingsEntryRow(icon = Icons.Filled.MusicNote, titleRes = R.string.music_source_settings_title, subtitleRes = R.string.music_source_settings_sub) { onNavigateToMusicSources() }
            HorizontalDivider(color = DarkSurfaceVariant.copy(alpha = 0.3f), modifier = Modifier.padding(horizontal = 20.dp))
            SettingsEntryRow(icon = Icons.Filled.Info, titleRes = R.string.history_title, subtitleRes = R.string.history_subtitle) { onNavigateToHistory() }
        }
    }
}

// ── 子页面通用脚手架 ──────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubScreenScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    if (Ios) {
        Column(Modifier.fillMaxSize().pageBackground().safeDrawingPadding()) {
            Box(Modifier.fillMaxWidth().heightIn(min=52.dp),contentAlignment=Alignment.Center) {
                IconButton(onClick=onBack,modifier=Modifier.align(Alignment.CenterStart).padding(start=10.dp).size(42.dp).iosGlass(21.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft,stringResource(R.string.common_back),
                        Modifier.size(28.dp),tint=TextPrimary)
                }
                Text(title,Modifier.padding(horizontal=58.dp),textAlign=TextAlign.Center,
                    color=TextPrimary,fontSize=17.sp,fontWeight=FontWeight.SemiBold)
            }
            androidx.compose.runtime.CompositionLocalProvider(
                com.asmrhelper.ui.components.LocalGroupedSettings provides true) {
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                    .padding(bottom=32.dp),content=content)
            }
        }
        return
    }
    Scaffold(
        modifier = Modifier.pageBackground(),
        topBar = {
            com.asmrhelper.ui.components.PageHeader(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.common_back), tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (Ios || Illustrated) androidx.compose.ui.graphics.Color.Transparent else DarkBackground,
                    scrolledContainerColor = if (Ios || Illustrated) androidx.compose.ui.graphics.Color.Transparent else DarkBackground,
                    titleContentColor = TextPrimary
                )
            )
        },
        containerColor = if (Ios || Illustrated) androidx.compose.ui.graphics.Color.Transparent else DarkBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            val column=this
            androidx.compose.runtime.CompositionLocalProvider(
                com.asmrhelper.ui.components.LocalGroupedSettings provides Ios
            ) { column.content() }
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  1. 个人偏好（隐私 + 通知与锁屏）
// ═══════════════════════════════════════════════════════════

@Composable
private fun PersonalPreferenceScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    val isPrivacyMode by viewModel.isPrivacyMode.collectAsStateWithLifecycle()
    val showNotification by viewModel.showNotification.collectAsStateWithLifecycle()
    val showOnLockScreen by viewModel.showOnLockScreen.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val autoPlayEnabled by viewModel.autoPlayEnabled.collectAsStateWithLifecycle()
    val killOnTaskRemoved by viewModel.killOnTaskRemoved.collectAsStateWithLifecycle()
    val hideStatusBar by viewModel.hideStatusBar.collectAsStateWithLifecycle()
    val displayScale by viewModel.displayScale.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Android 13+ requires runtime permission for notifications
    val notifyPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setShowNotification(true)
        } else {
            Toast.makeText(context, context.getString(R.string.settings_notif_permission_needed), Toast.LENGTH_SHORT).show()
        }
    }

    SubScreenScaffold(title = stringResource(R.string.category_personal), onBack = onBack) {
        val appearance = LocalAppearance.current
        SectionHeader(Icons.Filled.Swipe,tr("切页动画","Page transition"))
        Card(Modifier.fillMaxWidth().padding(horizontal=16.dp)) {
            Column(Modifier.padding(horizontal=14.dp,vertical=12.dp)) {
                SettingsSegments(listOf(tr("平直","Slide"),tr("翻页","Turn"),tr("推叠","Stack")),
                    appearance.pageMotion,appearance::changePageMotion)
                if (LowMotion) Text(tr("减少动态效果已开启，当前使用平直切换","Reduced motion uses the slide transition"),
                    Modifier.padding(top=8.dp),fontSize=12.sp,color=TextSecondary)
            }
        }
        MusicInteractionSettings()
        ScreenAwakeSettings()
        com.asmrhelper.ui.games.TownOptions()
        SectionHeader(icon = Icons.Filled.Lock, title = stringResource(R.string.settings_privacy_section))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_privacy_mode), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(
                        stringResource(R.string.settings_privacy_mode_desc),
                        color = TextHint,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = isPrivacyMode,
                    onCheckedChange = { viewModel.setPrivacyMode(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LocalAccentColor.current,
                        checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f),
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = DarkSurfaceVariant
                    )
                )
            }
        }

        SectionSpacer()

        SectionHeader(icon = Icons.Filled.Info, title = stringResource(R.string.settings_notif_lock_section))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            // 下拉通知栏播放控件
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_notif_control), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(
                        stringResource(R.string.settings_notif_control_desc),
                        color = TextHint,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = showNotification,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                if (ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.POST_NOTIFICATIONS)
                                    != PackageManager.PERMISSION_GRANTED) {
                                    notifyPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    return@Switch
                                }
                            }
                            viewModel.setShowNotification(true)
                        } else {
                            viewModel.setShowNotification(false)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LocalAccentColor.current,
                        checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f),
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = DarkSurfaceVariant
                    )
                )
            }

            HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

            // 后台播放保活（电池优化白名单）
            val isWhitelisted = BatteryOptimizationHelper.isWhitelisted(context)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .clickable {
                        try {
                            BatteryOptimizationHelper.openBatterySettings(context)
                            Toast.makeText(
                                context,
                                context.getString(R.string.settings_battery_find_hint),
                                Toast.LENGTH_LONG
                            ).show()
                        } catch (e: Exception) {
                            Toast.makeText(context, context.getString(R.string.settings_open_failed, e.message), Toast.LENGTH_SHORT).show()
                        }
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_background_keep_alive), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(
                        if (isWhitelisted) stringResource(R.string.settings_battery_whitelisted)
                        else stringResource(R.string.settings_battery_not_whitelisted),
                        color = if (isWhitelisted) Color(0xFF4CAF50) else TextHint,
                        fontSize = 12.sp
                    )
                }
                Icon(Icons.Filled.ChevronRight, null, tint = TextHint, modifier = Modifier.size(20.dp))
            }

            HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

            // 锁屏界面展示
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_lock_screen), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(
                        stringResource(R.string.settings_lock_screen_desc),
                        color = TextHint,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = showOnLockScreen,
                    onCheckedChange = { viewModel.setShowOnLockScreen(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LocalAccentColor.current,
                        checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f),
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = DarkSurfaceVariant
                    )
                )
            }
            WallpaperOptions(showOnLockScreen,isPrivacyMode)
        }

        SectionSpacer()

        SectionHeader(icon = Icons.Filled.Translate, title = stringResource(R.string.language_title))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                if (Ios) SettingsSegments(listOf(stringResource(R.string.language_follow_system),stringResource(R.string.language_zh),stringResource(R.string.language_en)),appLanguage) {
                    if (it!=appLanguage) { viewModel.setAppLanguage(it); (context as? Activity)?.recreate() }
                } else Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        stringResource(R.string.language_follow_system),
                        stringResource(R.string.language_zh),
                        stringResource(R.string.language_en)
                    ).forEachIndexed { index, label ->
                        val selected = index == appLanguage
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selected) LocalAccentColor.current.copy(alpha = 0.15f)
                                    else DarkSurfaceVariant
                                )
                                .clickable {
                                    if (index != appLanguage) {
                                        viewModel.setAppLanguage(index)
                                        (context as? android.app.Activity)?.recreate()
                                    }
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = if (selected) LocalAccentColor.current else TextHint,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
        SectionSpacer()

        SectionHeader(icon = Icons.Filled.PlayArrow, title = stringResource(R.string.settings_auto_play))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            // 自动播放
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_auto_play), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(stringResource(R.string.settings_auto_play_desc), color = TextHint, fontSize = 12.sp)
                }
                Switch(
                    checked = autoPlayEnabled,
                    onCheckedChange = { viewModel.setAutoPlayEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LocalAccentColor.current,
                        checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f)
                    )
                )
            }

            HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

            // 清除最近任务时结束进程
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_kill_on_task_removed), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(stringResource(R.string.settings_kill_on_task_removed_desc), color = TextHint, fontSize = 12.sp)
                }
                Switch(
                    checked = killOnTaskRemoved,
                    onCheckedChange = { viewModel.setKillOnTaskRemoved(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LocalAccentColor.current,
                        checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f)
                    )
                )
            }
        }

        SectionSpacer()

        SectionHeader(icon = Icons.Filled.Accessibility, title = stringResource(R.string.settings_accessibility_section))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            // 显示大小缩放
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                var scaleValue by remember { androidx.compose.runtime.mutableFloatStateOf(displayScale) }
                Text(stringResource(R.string.settings_display_scale), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                Text(
                    stringResource(R.string.settings_display_scale_desc, (scaleValue * 100).toInt()),
                    color = TextHint,
                    fontSize = 12.sp
                )
                Slider(
                    value = scaleValue,
                    onValueChange = { scaleValue = it },
                    onValueChangeFinished = { viewModel.setDisplayScale(scaleValue) },
                    valueRange = 0.8f..1.3f,
                    steps = 9,
                    colors = SliderDefaults.colors(
                        thumbColor = LocalAccentColor.current,
                        activeTrackColor = LocalAccentColor.current,
                        inactiveTrackColor = DarkSurfaceVariant
                    )
                )
            }

            HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

            // 隐藏状态栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_hide_status_bar), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(stringResource(R.string.settings_hide_status_bar_desc), color = TextHint, fontSize = 12.sp)
                }
                Switch(
                    checked = hideStatusBar,
                    onCheckedChange = { viewModel.setHideStatusBar(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LocalAccentColor.current,
                        checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f)
                    )
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  1.5 管理个人账号
// ═══════════════════════════════════════════════════════════

@Composable
private fun AccountManagementScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.refreshAccounts() }

    SubScreenScaffold(title = stringResource(R.string.category_accounts), onBack = onBack) {
        SectionHeader(icon = Icons.Filled.Person, title = stringResource(R.string.category_accounts))

        accounts.forEach { account ->
            AccountCard(
                config = account.config,
                nickname = account.nickname,
                loginTime = account.loginTime,
                connectionStatus = connectionStatus,
                onCheckConnection = { viewModel.checkConnection(account.config.id) },
                source = viewModel.musicSourceFor(account.config)
            )
        }
    }
}

@Composable
private fun AccountCard(
    config: SourceConfig,
    nickname: String,
    loginTime: Long,
    connectionStatus: Map<String, Boolean?>,
    onCheckConnection: () -> Unit,
    source: MusicSource
) {
    val context = LocalContext.current
    // 登录态以音源自身的 cookie 判定为准（网页扫码登录时 nickname 为空，不能用昵称判断）。
    val isLoggedIn by source.isLoggedIn.collectAsStateWithLifecycle()
    val status = connectionStatus[config.id]
    val checked = config.id in connectionStatus

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(config.displayNameRes),
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = themeWeight(FontWeight.Bold)
                )
                Text(
                    if (isLoggedIn) stringResource(R.string.profile_logged_in) else stringResource(R.string.profile_not_logged_in),
                    color = if (isLoggedIn) LocalAccentColor.current else TextHint,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(8.dp))

            if (isLoggedIn) {
                AccountInfoRow(stringResource(R.string.settings_account_username), nickname.ifBlank { "—" })
                AccountInfoRow(
                    stringResource(R.string.settings_account_login_time),
                    formatLoginTime(context, loginTime)
                )
            } else {
                val expired = config.id == "netease" && loginTime > 0
                Text(
                    stringResource(if (expired) R.string.settings_account_expired else R.string.settings_account_not_logged),
                    color = if (expired) ErrorRed else TextHint,
                    fontSize = 12.sp
                )
            }

            if (isLoggedIn) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.settings_account_check_connection),
                        color = TextPrimary,
                        fontSize = 14.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (checked) {
                            val statusText = when (status) {
                                null -> stringResource(R.string.settings_account_checking)
                                true -> stringResource(R.string.settings_account_connection_ok)
                                else -> stringResource(R.string.settings_account_connection_fail)
                            }
                            val statusColor = when (status) {
                                null -> TextHint
                                true -> Color(0xFF4CAF50)
                                else -> ErrorRed
                            }
                            Text(statusText, color = statusColor, fontSize = 13.sp)
                            Spacer(Modifier.width(8.dp))
                        }
                        TextButton(onClick = onCheckConnection, enabled = !checked || status != null) {
                            Text(
                                stringResource(R.string.settings_account_check_connection),
                                color = LocalAccentColor.current,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextHint, fontSize = 13.sp)
        Text(value, color = TextSecondary, fontSize = 13.sp)
    }
}

private fun formatLoginTime(context: android.content.Context, loginTime: Long): String {
    if (loginTime <= 0L) return "—"
    return java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
        .format(java.util.Date(loginTime))
}

// ═══════════════════════════════════════════════════════════
//  2. 播放设置
// ═══════════════════════════════════════════════════════════

@Composable
private fun PlaybackSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    val loopMode by viewModel.loopMode.collectAsStateWithLifecycle()
    val fadeOutMode by viewModel.fadeOutMode.collectAsStateWithLifecycle()
    val rememberPlayback by viewModel.rememberPlayback.collectAsStateWithLifecycle()
    val ambientFadeMs by viewModel.ambientFadeMs.collectAsStateWithLifecycle()
    val pauseFadeMs by viewModel.pauseFadeMs.collectAsStateWithLifecycle()
    val ambientFade by viewModel.ambientFadeEnabled.collectAsStateWithLifecycle()
    val bluetoothStop by viewModel.bluetoothStopEnabled.collectAsStateWithLifecycle()
    val bluetoothResume by viewModel.bluetoothResumeEnabled.collectAsStateWithLifecycle()
    val pauseOnOther by viewModel.pauseOnOtherAudio.collectAsStateWithLifecycle()
    val seekSeconds by viewModel.seekTimeSeconds.collectAsStateWithLifecycle()
    val volumeFadeMs by viewModel.volumeFadeMs.collectAsStateWithLifecycle()

    SubScreenScaffold(title = stringResource(R.string.category_playback), onBack = onBack) {
        SectionHeader(icon = Icons.Filled.Loop, title = stringResource(R.string.category_playback))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            var loopMenuExpanded by remember { mutableStateOf(false) }
            if (Ios) SettingsChoice(stringResource(R.string.settings_default_loop),
                    LoopMode.entries.map { stringResource(it.displayNameRes()) },
                    LoopMode.entries.indexOf(loopMode),Modifier.padding(horizontal=16.dp,vertical=3.dp)) { viewModel.setLoopMode(LoopMode.entries[it]) }
                else Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { loopMenuExpanded = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(stringResource(R.string.settings_default_loop), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(
                        stringResource(loopMode.displayNameRes()),
                        color = LocalAccentColor.current,
                        fontSize = 13.sp,
                        fontWeight = themeWeight(FontWeight.SemiBold)
                    )
                }
                Box {
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextHint)
                    DropdownMenu(
                        expanded = loopMenuExpanded,
                        onDismissRequest = { loopMenuExpanded = false }
                    ) {
                        LoopMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(stringResource(mode.displayNameRes()), color = TextPrimary)
                                        if (mode == loopMode) {
                                            Spacer(Modifier.width(8.dp))
                                            Icon(Icons.Filled.Check, null, tint = LocalAccentColor.current, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                },
                                onClick = {
                                    viewModel.setLoopMode(mode)
                                    loopMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            var fadeOutMenuExpanded by remember { mutableStateOf(false) }
            if (Ios) SettingsChoice(stringResource(R.string.settings_fade_out_mode),
                    listOf(stringResource(R.string.settings_fade_current),stringResource(R.string.settings_fade_end)),
                    fadeOutMode,Modifier.padding(horizontal=16.dp,vertical=3.dp)) { viewModel.setFadeOutMode(it) }
                else Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { fadeOutMenuExpanded = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(stringResource(R.string.settings_fade_out_mode), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(
                        if (fadeOutMode == 1) stringResource(R.string.settings_fade_end) else stringResource(R.string.settings_fade_current),
                        color = LocalAccentColor.current,
                        fontSize = 13.sp,
                        fontWeight = themeWeight(FontWeight.SemiBold)
                    )
                }
                Box {
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextHint)
                    DropdownMenu(
                        expanded = fadeOutMenuExpanded,
                        onDismissRequest = { fadeOutMenuExpanded = false }
                    ) {
                        listOf(stringResource(R.string.settings_fade_current), stringResource(R.string.settings_fade_end)).forEachIndexed { i, label ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(label, color = TextPrimary)
                                        if (i == fadeOutMode) {
                                            Spacer(Modifier.width(8.dp))
                                            Icon(Icons.Filled.Check, null, tint = LocalAccentColor.current, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                },
                                onClick = {
                                    viewModel.setFadeOutMode(i)
                                    fadeOutMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_remember_playback), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(
                        stringResource(R.string.settings_remember_playback_desc),
                        color = TextHint,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = rememberPlayback,
                    onCheckedChange = { viewModel.setRememberPlayback(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LocalAccentColor.current,
                        checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f),
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = DarkSurfaceVariant
                    )
                )
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_ambient_fade), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(
                        stringResource(R.string.settings_ambient_fade_desc),
                        color = TextHint,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = ambientFade,
                    onCheckedChange = { viewModel.setAmbientFadeEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LocalAccentColor.current,
                        checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f),
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = DarkSurfaceVariant
                    )
                )
            }
            if (ambientFade) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.fade_each, ambientFadeMs / 1000f), color = TextSecondary, fontSize = 13.sp)
                    Slider(value = ambientFadeMs.toFloat(), onValueChange = { viewModel.setAmbientFadeMs(it.toInt()) },
                        valueRange = 300f..1000f, steps = 6)
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_bluetooth_stop), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(stringResource(R.string.settings_bluetooth_stop_desc), color = TextHint, fontSize = 12.sp)
                }
                Switch(
                    checked = bluetoothStop,
                    onCheckedChange = { viewModel.setBluetoothStopEnabled(it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = LocalAccentColor.current, checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f), uncheckedThumbColor = TextSecondary, uncheckedTrackColor = DarkSurfaceVariant)
                )
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_bluetooth_resume), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(stringResource(R.string.settings_bluetooth_resume_desc), color = TextHint, fontSize = 12.sp)
                }
                Switch(
                    checked = bluetoothResume,
                    onCheckedChange = { viewModel.setBluetoothResumeEnabled(it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = LocalAccentColor.current, checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f), uncheckedThumbColor = TextSecondary, uncheckedTrackColor = DarkSurfaceVariant)
                )
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_pause_on_other), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(stringResource(R.string.settings_pause_on_other_desc), color = TextHint, fontSize = 12.sp)
                }
                Switch(
                    checked = pauseOnOther,
                    onCheckedChange = { viewModel.setPauseOnOtherAudio(it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = LocalAccentColor.current, checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f), uncheckedThumbColor = TextSecondary, uncheckedTrackColor = DarkSurfaceVariant)
                )
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(androidx.compose.ui.res.pluralStringResource(R.plurals.settings_seek_seconds, seekSeconds, seekSeconds), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                Slider(
                    value = seekSeconds.toFloat(),
                    onValueChange = { viewModel.setSeekTimeSeconds(it.toInt()) },
                    valueRange = 5f..30f,
                    steps = 24,
                    colors = SliderDefaults.colors(thumbColor = LocalAccentColor.current, activeTrackColor = LocalAccentColor.current)
                )
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(
                    if (volumeFadeMs == 0) stringResource(R.string.settings_volume_fade_off) else stringResource(R.string.settings_volume_fade, volumeFadeMs),
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = themeWeight(FontWeight.Medium)
                )
                Slider(
                    value = volumeFadeMs.toFloat(),
                    onValueChange = { viewModel.setVolumeFadeMs(it.toInt()) },
                    valueRange = 0f..3000f,
                    steps = 29,
                    colors = SliderDefaults.colors(thumbColor = LocalAccentColor.current, activeTrackColor = LocalAccentColor.current)
                )
                Text(stringResource(R.string.settings_volume_fade_desc), color = TextHint, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.pause_fade), Modifier.weight(1f), color = TextPrimary,
                        fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    var lastDuration by remember { mutableIntStateOf(if (pauseFadeMs > 0) pauseFadeMs else 500) }
                    Switch(checked = pauseFadeMs > 0, onCheckedChange = {
                        if (!it) lastDuration = pauseFadeMs
                        viewModel.setPauseFadeMs(if (it) lastDuration else 0)
                    })
                }
                if (pauseFadeMs > 0) {
                    Text(stringResource(R.string.fade_pause_time, pauseFadeMs / 1000f), color = TextSecondary, fontSize = 13.sp)
                    Slider(value = pauseFadeMs.toFloat(), onValueChange = { viewModel.setPauseFadeMs(it.toInt()) },
                        valueRange = 100f..3000f, steps = 28)
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  4. 外观与主题
// ═══════════════════════════════════════════════════════════

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    val savedColorIndex by viewModel.bgColorIndex.collectAsStateWithLifecycle()
    val bgColorIndex = savedColorIndex.coerceIn(SettingsViewModel.bgColorOptions.indices)
    val themePresetOrdinal by viewModel.themePresetOrdinal.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val backgroundContrastMode by viewModel.backgroundContrastMode.collectAsStateWithLifecycle()
    val blurBackgroundImage by viewModel.blurBackgroundImage.collectAsStateWithLifecycle()
    val appFontPath by viewModel.appFontPath.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showFontDialog by remember { mutableStateOf(false) }
    val fontPreference = glassPrefs
    val fontLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val imported = AppFont.importFont(context, uri)
            if (imported != null) {
                fontPreference.font(false)
                viewModel.setAppFontPath(imported)
                Toast.makeText(context, R.string.settings_font_imported, Toast.LENGTH_SHORT).show()
                (context as? Activity)?.recreate()
            } else {
                Toast.makeText(context, R.string.settings_font_import_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    SubScreenScaffold(title = stringResource(R.string.category_appearance), onBack = onBack) {
        Box(Modifier.padding(horizontal = 16.dp)) { Entry(Panel.BACKDROP) }
        val look = LocalAppearance.current
        com.asmrhelper.ui.components.InterfacePicker()
        if (Ios) MaterialPreferences()
        StylePicker()
        com.asmrhelper.ui.play.CoverOptions()
        com.asmrhelper.ui.play.PlayerChoice("fish_power", R.string.option_fish)
        if (Style == ThemeStyle.FRESH) com.asmrhelper.ui.play.PlayerChoice("season", R.string.option_season)
        SectionHeader(icon = Icons.Filled.Palette, title = stringResource(R.string.settings_appearance_section))
        if (!Illustrated) Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(stringResource(R.string.theme_mode), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                Text(
                    stringResource(R.string.theme_mode_desc),
                    color = TextHint,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(12.dp))
                if (Ios) SettingsSegments(listOf(stringResource(R.string.theme_follow_system),stringResource(R.string.theme_light),stringResource(R.string.theme_dark)),if (Soft) look.motion["pearl_mode"] else themeMode) {
                    if (look.soft) look.motion["pearl_mode"]=it else viewModel.setThemeMode(it)
                } else Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        stringResource(R.string.theme_follow_system),
                        stringResource(R.string.theme_light),
                        stringResource(R.string.theme_dark)
                    ).forEachIndexed { index, label ->
                        val selected = index == (if (Soft) look.motion["pearl_mode"] else themeMode)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selected) LocalAccentColor.current.copy(alpha = 0.15f)
                                    else DarkSurfaceVariant
                                )
                                .clickable { if (look.soft) look.motion["pearl_mode"] = index else viewModel.setThemeMode(index) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = if (selected) LocalAccentColor.current else TextHint,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            if (Styled) {
                val image by viewModel.globalImage.collectAsStateWithLifecycle()
                val options = SettingsViewModel.bgColorOptions
                val selected = when {
                    image != null -> -2
                    look.asmrBase -> -1
                    else -> bgColorIndex
                }
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(stringResource(R.string.ui_background), color = TextPrimary, fontWeight = themeWeight(FontWeight.Medium))
                    Text(stringResource(when (selected) {
                        -2 -> R.string.ui_global
                        -1 -> R.string.ui_base
                        else -> options[selected].labelRes
                    }), fontSize = 13.sp, color = LocalAccentColor.current)
                    FlowRow(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (index in -1..options.lastIndex) {
                            val option = options.getOrNull(index)
                            val name = stringResource(option?.labelRes ?: R.string.ui_base)
                            Box(Modifier.size(48.dp).selectable(selected == index) {
                                look.asmrDefault(index == -1)
                                viewModel.selectBackgroundColor(if (index == -1) bgColorIndex else index)
                            }.semantics { contentDescription = name }.padding(5.dp)
                                .then(if (selected == index) Modifier.border(2.dp, LocalAccentColor.current, CircleShape) else Modifier)
                                .padding(4.dp).softSurface(15.dp, 2.dp).clip(CircleShape)
                                .then(if (Illustrated && option == null) Modifier.sceneBackdrop(preview = true) else Modifier)
                                .then(if (option != null) Modifier.background(option.brush) else Modifier))
                        }
                    }
                    Text(stringResource(R.string.ui_priority), fontSize = 12.sp, color = TextHint)
                }
                return@Card
            }
            val option = SettingsViewModel.bgColorOptions[bgColorIndex]

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.cycleBgColor()
                        look.asmrDefault(false)
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(option.brush)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(stringResource(R.string.settings_bg_solid), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                        Text(stringResource(option.labelRes), color = LocalAccentColor.current, fontSize = 13.sp, fontWeight = themeWeight(FontWeight.SemiBold))
                    }
                }
                Icon(Icons.Filled.ChevronRight, null, tint = TextHint)
            }
        }

        if (!Illustrated) Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(stringResource(R.string.settings_theme_accent), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (Styled) TextButton(onClick = { look.accent(-1) }) {
                        Text(stringResource(R.string.ui_theme_default), color = Iris)
                    }
                    ThemePreset.entries.forEach { preset ->
                        val isSelected = preset.ordinal == (if (Styled) look.tint else themePresetOrdinal)
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) preset.accent.copy(alpha = 0.15f)
                                    else DarkSurfaceVariant
                                )
                                .clickable { if (look.style != ThemeStyle.CLASSIC) look.accent(preset.ordinal) else viewModel.setThemePresetOrdinal(preset.ordinal) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(preset.accent)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(preset.labelRes),
                                    color = if (isSelected) preset.accent else TextHint,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_bg_contrast), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(stringResource(R.string.settings_bg_contrast_desc), color = TextHint, fontSize = 12.sp)
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = backgroundContrastMode,
                    onCheckedChange = { viewModel.setBackgroundContrastMode(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LocalAccentColor.current,
                        checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f)
                    )
                )
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_blur_bg_image), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(stringResource(R.string.settings_blur_bg_image_desc), color = TextHint, fontSize = 12.sp)
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = blurBackgroundImage,
                    onCheckedChange = { viewModel.setBlurBackgroundImage(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LocalAccentColor.current,
                        checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f)
                    )
                )
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showFontDialog = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val currentFont = appFontPath
                Column {
                    Text(stringResource(R.string.settings_font_type), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(
                        if (fontPreference.inter) "Inter" else if (currentFont == null) stringResource(R.string.settings_font_follow_system) else File(currentFont).name,
                        color = LocalAccentColor.current,
                        fontSize = 13.sp,
                        fontWeight = themeWeight(FontWeight.SemiBold)
                    )
                }
                Icon(Icons.Filled.ChevronRight, null, tint = TextHint)
            }
        }

    }

    if (showFontDialog) {
        AlertDialog(
            scroll = true,
            onDismissRequest = { showFontDialog = false },
            title = { Text(stringResource(R.string.settings_font_type), color = TextPrimary) },
            text = {
                Column {
                    TextButton(
                        onClick = {
                            fontPreference.font(false)
                            viewModel.setAppFontPath(null)
                            showFontDialog = false
                            (context as? Activity)?.recreate()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(R.string.settings_font_follow_system),
                            color = if (!fontPreference.inter && appFontPath == null) LocalAccentColor.current else TextSecondary,
                            fontSize = 14.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    TextButton(onClick = {
                        fontPreference.font(true)
                        showFontDialog = false
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Inter   ·   NACRE  09:41", Modifier.fillMaxWidth(),
                            fontFamily = remember { interFamily() },
                            color = if (fontPreference.inter) LocalAccentColor.current else TextSecondary)
                    }
                    TextButton(
                        onClick = {
                            showFontDialog = false
                            fontLauncher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(R.string.settings_font_import),
                            color = TextSecondary,
                            fontSize = 14.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showFontDialog = false }) {
                    Text(stringResource(R.string.common_cancel), color = TextSecondary)
                }
            },
            containerColor = DarkSurface,
            shape = RoundedCornerShape(14.dp)
        )
    }
}

// ═══════════════════════════════════════════════════════════
//  5. 存储管理
// ═══════════════════════════════════════════════════════════

@Composable
private fun StorageSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    val audioCount by viewModel.audioCount.collectAsStateWithLifecycle()
    val playlistCount by viewModel.playlistCount.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showClearImageDialog by remember { mutableStateOf(false) }

    SubScreenScaffold(title = stringResource(R.string.category_storage), onBack = onBack) {
        Box(Modifier.padding(horizontal = 16.dp)) { Entry(Panel.BACKUP) }
        SectionHeader(icon = Icons.Filled.Storage, title = stringResource(R.string.settings_cache_section))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showClearImageDialog = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Delete, null, tint = ErrorRed.copy(alpha = 0.8f))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.settings_clear_image_cache), color = TextPrimary, fontSize = 15.sp)
                }
                Icon(Icons.Filled.ChevronRight, null, tint = TextHint)
            }

            HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.clearAudioCache { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Delete, null, tint = ErrorRed.copy(alpha = 0.8f))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.settings_clear_all_cache), color = TextPrimary, fontSize = 15.sp)
                }
                Icon(Icons.Filled.ChevronRight, null, tint = TextHint)
            }

            HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.settings_db_stats), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                Row {
                    Text(stringResource(R.string.settings_stat_audio, audioCount), color = LocalAccentColor.current, fontSize = 13.sp)
                    Spacer(Modifier.width(16.dp))
                    Text(stringResource(R.string.settings_stat_playlist, playlistCount), color = LocalAccentColor.current, fontSize = 13.sp)
                }
            }
        }
    }

    // ── 确认对话框：清除图片缓存 ───────────────────────
    if (showClearImageDialog) {
        AlertDialog(
            scroll = true,
            onDismissRequest = { showClearImageDialog = false },
            title = { Text(stringResource(R.string.settings_clear_image_cache)) },
            text = { Text(stringResource(R.string.settings_clear_image_cache_confirm)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearImageCache { success ->
                            val msg = if (success) context.getString(R.string.settings_image_cache_cleared) else context.getString(R.string.settings_clear_failed)
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                        showClearImageDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LocalAccentColor.current)
                ) {
                    Text(stringResource(R.string.common_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearImageDialog = false }) {
                    Text(stringResource(R.string.common_cancel), color = TextSecondary)
                }
            },
            containerColor = DarkSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary
        )
    }
}

// ═══════════════════════════════════════════════════════════
//  6. 环境音管理
// ═══════════════════════════════════════════════════════════

@Composable
private fun AmbientSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    val ambientAudios by viewModel.ambientAudios.collectAsStateWithLifecycle()
    val selectedAmbient by viewModel.selectedAmbient.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val ambientLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val file = File(context.cacheDir, "ambient_${System.currentTimeMillis()}.audio")
            context.contentResolver.openInputStream(it)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            viewModel.addAmbientAudio(file.absolutePath)
            Toast.makeText(context, context.getString(R.string.settings_ambient_imported), Toast.LENGTH_SHORT).show()
        }
    }

    SubScreenScaffold(title = stringResource(R.string.category_ambient), onBack = onBack) {
        SectionHeader(icon = Icons.Filled.MusicNote, title = stringResource(R.string.category_ambient))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { ambientLauncher.launch("audio/*") }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Add, null, tint = LocalAccentColor.current)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.settings_import_ambient), color = TextPrimary, fontSize = 15.sp)
                }
                Icon(Icons.Filled.ChevronRight, null, tint = TextHint)
            }

            if (ambientAudios.isNotEmpty()) {
                HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))
                ambientAudios.forEach { path ->
                    val name = File(path).name
                    val isSelected = selectedAmbient == path
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.selectAmbient(if (isSelected) null else path)
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = name,
                            color = if (isSelected) LocalAccentColor.current else TextPrimary,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row {
                            if (isSelected) {
                                Icon(Icons.Filled.Check, null, tint = LocalAccentColor.current, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                            }
                            Icon(
                                Icons.Filled.Delete, stringResource(R.string.common_delete),
                                tint = ErrorRed.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp).clickable { viewModel.removeAmbientAudio(path) }
                            )
                        }
                    }
                    HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))
                }
            }
        }
        SectionHeader(icon = Icons.Filled.MusicNote, title = stringResource(R.string.ambient_sources))
        Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface)) {
            Text(stringResource(R.string.ambient_source_note), Modifier.padding(16.dp), color = TextHint, fontSize = 13.sp)
            listOf(
                Triple("Freesound", R.string.ambient_forest, "https://freesound.org/people/sensingtheforest/packs/42937/"),
                Triple("Wikimedia Commons", R.string.ambient_rain, "https://commons.wikimedia.org/wiki/Category:Sounds_of_rain"),
                Triple("OpenGameArt", R.string.ambient_loops, "https://opengameart.org/content/forest-ambience")
            ).forEach { (name, label, url) ->
                Column(Modifier.fillMaxWidth().clickable {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    } catch (_: android.content.ActivityNotFoundException) {
                        Toast.makeText(context, R.string.settings_open_failed, Toast.LENGTH_SHORT).show()
                    }
                }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(name + "  ·  " + stringResource(label), color = TextPrimary, fontSize = 14.sp)
                    Text(url, color = LocalAccentColor.current, fontSize = 12.sp)
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  7. 歌词设置
// ═══════════════════════════════════════════════════════════

@Composable
private fun LyricsSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    val lyricsFontSizeImmersive by viewModel.lyricsFontSizeImmersive.collectAsStateWithLifecycle()
    val lyricsFontSizeNormal by viewModel.lyricsFontSizeNormal.collectAsStateWithLifecycle()
    val lyricsShadow by viewModel.lyricsShadowEnabled.collectAsStateWithLifecycle()
    val lyricsLineSpacingImmersive by viewModel.lyricsLineSpacingImmersive.collectAsStateWithLifecycle()
    val lyricsLineSpacingNormal by viewModel.lyricsLineSpacingNormal.collectAsStateWithLifecycle()
    val lyricsDisplayArea by viewModel.lyricsDisplayArea.collectAsStateWithLifecycle()
    val lyricsAlignment by viewModel.lyricsAlignment.collectAsStateWithLifecycle()
    val lyricsMode by viewModel.lyricsMode.collectAsStateWithLifecycle()
    val lyricsScrollStyle by viewModel.lyricsScrollStyle.collectAsStateWithLifecycle()

    SubScreenScaffold(title = stringResource(R.string.category_lyrics), onBack = onBack) {
        SectionHeader(icon = Icons.Filled.MusicNote, title = stringResource(R.string.category_lyrics))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                var modeExpanded by remember { mutableStateOf(false) }
                if (Ios) SettingsChoice(stringResource(R.string.lyric_mode),
                    listOf(stringResource(R.string.lyric_mode_jump),stringResource(R.string.lyric_mode_scroll)),
                    lyricsMode) { viewModel.setLyricsMode(it) }
                else Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { modeExpanded = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(stringResource(R.string.lyric_mode), color = TextPrimary, fontSize = 14.sp)
                        Text(
                            if (lyricsMode == 1) stringResource(R.string.lyric_mode_scroll) else stringResource(R.string.lyric_mode_jump),
                            color = LocalAccentColor.current,
                            fontSize = 12.sp
                        )
                    }
                    Box {
                        Icon(Icons.Filled.ChevronRight, null, tint = TextHint)
                        DropdownMenu(expanded = modeExpanded, onDismissRequest = { modeExpanded = false }) {
                            listOf(stringResource(R.string.lyric_mode_jump), stringResource(R.string.lyric_mode_scroll)).forEachIndexed { i, label ->
                                DropdownMenuItem(
                                    text = { Text(label, color = TextPrimary) },
                                    onClick = { viewModel.setLyricsMode(i); modeExpanded = false }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                    thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(vertical=8.dp))

                var scrollStyleExpanded by remember { mutableStateOf(false) }
                if (Ios) SettingsChoice(stringResource(R.string.lyrics_scroll_style),
                    listOf(stringResource(R.string.lyrics_scroll_style_flat),stringResource(R.string.lyrics_scroll_style_fisheye)),
                    lyricsScrollStyle) { viewModel.setLyricsScrollStyle(it) }
                else Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { scrollStyleExpanded = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(stringResource(R.string.lyrics_scroll_style), color = TextPrimary, fontSize = 14.sp)
                        Text(
                            if (lyricsScrollStyle == 1) stringResource(R.string.lyrics_scroll_style_fisheye) else stringResource(R.string.lyrics_scroll_style_flat),
                            color = LocalAccentColor.current,
                            fontSize = 12.sp
                        )
                    }
                    Box {
                        Icon(Icons.Filled.ChevronRight, null, tint = TextHint)
                        DropdownMenu(expanded = scrollStyleExpanded, onDismissRequest = { scrollStyleExpanded = false }) {
                            listOf(stringResource(R.string.lyrics_scroll_style_flat), stringResource(R.string.lyrics_scroll_style_fisheye)).forEachIndexed { i, label ->
                                DropdownMenuItem(
                                    text = { Text(label, color = TextPrimary) },
                                    onClick = { viewModel.setLyricsScrollStyle(i); scrollStyleExpanded = false }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                    thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(vertical=8.dp))

                Text(
                    stringResource(R.string.settings_lyrics_mode_immersive),
                    color = LocalAccentColor.current,
                    fontSize = 14.sp,
                    fontWeight = themeWeight(FontWeight.SemiBold)
                )
                Text(stringResource(R.string.settings_lyrics_font_size, lyricsFontSizeImmersive), color = TextPrimary, fontSize = 14.sp)
                Slider(
                    value = lyricsFontSizeImmersive.toFloat(),
                    onValueChange = { viewModel.setLyricsFontSize(0, it.toInt()) },
                    valueRange = 10f..32f,
                    steps = 21,
                    colors = SliderDefaults.colors(thumbColor = LocalAccentColor.current, activeTrackColor = LocalAccentColor.current)
                )

                Text(stringResource(R.string.settings_lyrics_line_spacing, "%.1f".format(lyricsLineSpacingImmersive)), color = TextPrimary, fontSize = 14.sp)
                Slider(
                    value = lyricsLineSpacingImmersive,
                    onValueChange = { viewModel.setLyricsLineSpacing(0, it) },
                    valueRange = 1f..3f,
                    colors = SliderDefaults.colors(thumbColor = LocalAccentColor.current, activeTrackColor = LocalAccentColor.current)
                )

                HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                    thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(vertical=8.dp))

                Text(
                    stringResource(R.string.settings_lyrics_mode_normal),
                    color = LocalAccentColor.current,
                    fontSize = 14.sp,
                    fontWeight = themeWeight(FontWeight.SemiBold)
                )
                Text(stringResource(R.string.settings_lyrics_font_size, lyricsFontSizeNormal), color = TextPrimary, fontSize = 14.sp)
                Slider(
                    value = lyricsFontSizeNormal.toFloat(),
                    onValueChange = { viewModel.setLyricsFontSize(1, it.toInt()) },
                    valueRange = 10f..32f,
                    steps = 21,
                    colors = SliderDefaults.colors(thumbColor = LocalAccentColor.current, activeTrackColor = LocalAccentColor.current)
                )

                Text(stringResource(R.string.settings_lyrics_line_spacing, "%.1f".format(lyricsLineSpacingNormal)), color = TextPrimary, fontSize = 14.sp)
                Slider(
                    value = lyricsLineSpacingNormal,
                    onValueChange = { viewModel.setLyricsLineSpacing(1, it) },
                    valueRange = 1f..3f,
                    colors = SliderDefaults.colors(thumbColor = LocalAccentColor.current, activeTrackColor = LocalAccentColor.current)
                )

                HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                    thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(vertical=8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_lyrics_shadow), color = TextPrimary, fontSize = 14.sp)
                        Text(stringResource(R.string.settings_lyrics_shadow_desc), color = TextHint, fontSize = 12.sp)
                    }
                    Switch(
                        checked = lyricsShadow,
                        onCheckedChange = { viewModel.setLyricsShadowEnabled(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = LocalAccentColor.current, checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f), uncheckedThumbColor = TextSecondary, uncheckedTrackColor = DarkSurfaceVariant)
                    )
                }

                HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                    thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(vertical=8.dp))

                var displayAreaExpanded by remember { mutableStateOf(false) }
                if (Ios) SettingsChoice(stringResource(R.string.settings_lyrics_display_area),
                    listOf(stringResource(R.string.settings_lyrics_area_top),stringResource(R.string.settings_lyrics_area_full)),
                    lyricsDisplayArea) { viewModel.setLyricsDisplayArea(it) }
                else Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { displayAreaExpanded = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(stringResource(R.string.settings_lyrics_display_area), color = TextPrimary, fontSize = 14.sp)
                        Text(if (lyricsDisplayArea == 0) stringResource(R.string.settings_lyrics_area_top) else stringResource(R.string.settings_lyrics_area_full), color = LocalAccentColor.current, fontSize = 12.sp)
                    }
                    Box {
                        Icon(Icons.Filled.ChevronRight, null, tint = TextHint)
                        DropdownMenu(expanded = displayAreaExpanded, onDismissRequest = { displayAreaExpanded = false }) {
                            listOf(stringResource(R.string.settings_lyrics_area_top), stringResource(R.string.settings_lyrics_area_full)).forEachIndexed { i, label ->
                                DropdownMenuItem(
                                    text = { Text(label, color = TextPrimary) },
                                    onClick = { viewModel.setLyricsDisplayArea(i); displayAreaExpanded = false }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                    thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(vertical=8.dp))

                var alignmentExpanded by remember { mutableStateOf(false) }
                if (Ios) SettingsChoice(stringResource(R.string.settings_lyrics_alignment),
                    listOf(stringResource(R.string.settings_lyrics_align_center),stringResource(R.string.settings_lyrics_align_left),stringResource(R.string.settings_lyrics_align_right)),
                    lyricsAlignment) { viewModel.setLyricsAlignment(it) }
                else Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { alignmentExpanded = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(stringResource(R.string.settings_lyrics_alignment), color = TextPrimary, fontSize = 14.sp)
                        Text(
                            listOf(stringResource(R.string.settings_lyrics_align_center), stringResource(R.string.settings_lyrics_align_left), stringResource(R.string.settings_lyrics_align_right))
                                .getOrElse(lyricsAlignment) { stringResource(R.string.settings_lyrics_align_center) },
                            color = LocalAccentColor.current,
                            fontSize = 12.sp
                        )
                    }
                    Box {
                        Icon(Icons.Filled.ChevronRight, null, tint = TextHint)
                        DropdownMenu(expanded = alignmentExpanded, onDismissRequest = { alignmentExpanded = false }) {
                            listOf(stringResource(R.string.settings_lyrics_align_center), stringResource(R.string.settings_lyrics_align_left), stringResource(R.string.settings_lyrics_align_right)).forEachIndexed { i, label ->
                                DropdownMenuItem(
                                    text = { Text(label, color = TextPrimary) },
                                    onClick = { viewModel.setLyricsAlignment(i); alignmentExpanded = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  8. 音频特效（可视化 + 音量触发 + 催眠）
// ═══════════════════════════════════════════════════════════

@Composable
private fun AudioEffectsSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    val context = LocalContext.current
    var spectrumExpanded by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val visualizerEnabled by viewModel.audioVisualizerEnabled.collectAsStateWithLifecycle()

    val triggerEnabled by viewModel.volumeTriggerEnabled.collectAsStateWithLifecycle()
    val triggerThreshold by viewModel.volumeTriggerThreshold.collectAsStateWithLifecycle()
    val hapticTriggerThreshold by viewModel.hapticTriggerThreshold.collectAsStateWithLifecycle()
    val triggerColor by viewModel.volumeTriggerColor.collectAsStateWithLifecycle()
    val triggerEmoji by viewModel.volumeTriggerEmoji.collectAsStateWithLifecycle()
    val triggerAnimType by viewModel.volumeTriggerAnimType.collectAsStateWithLifecycle()
    val triggerParticleCount by viewModel.triggerParticleCount.collectAsStateWithLifecycle()
    val triggerCooldownMs by viewModel.triggerCooldownMs.collectAsStateWithLifecycle()
    val hypnosisEnabled by viewModel.hypnosisModeEnabled.collectAsStateWithLifecycle()
    val hypnosisBgType by viewModel.hypnosisBgType.collectAsStateWithLifecycle()
    val playEffectsEnabled by viewModel.playEffectsEnabled.collectAsStateWithLifecycle()

    SubScreenScaffold(title = stringResource(R.string.category_audio_effects), onBack = onBack) {
        SectionHeader(icon = Icons.Filled.GraphicEq, title = stringResource(R.string.settings_visualizer_section))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.setAudioVisualizer(!visualizerEnabled)
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.GraphicEq, null, tint = if (visualizerEnabled) LocalAccentColor.current else TextHint)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.settings_enable_visualizer), color = if (visualizerEnabled) LocalAccentColor.current else TextPrimary, fontSize = 15.sp)
                }
                if (visualizerEnabled) Icon(Icons.Filled.Check, null, tint = LocalAccentColor.current, modifier = Modifier.size(20.dp))
            }
        }

        Row(Modifier.fillMaxWidth().clickable { spectrumExpanded = !spectrumExpanded }
            .padding(horizontal = 24.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.spectrum_settings), Modifier.weight(1f), color = TextPrimary, fontSize = 15.sp)
            Icon(Icons.Filled.ChevronRight, null, Modifier.rotate(if (spectrumExpanded) 90f else 0f), tint = TextSecondary)
        }
        if (spectrumExpanded) {
            com.asmrhelper.ui.play.SpectrumPicker()
            com.asmrhelper.ui.play.SpectrumOptions()
        }
        if (visualizerEnabled) com.asmrhelper.ui.play.SpectrumEntry(com.asmrhelper.ui.studio.LocalStudio.current.vm, Modifier.fillMaxWidth())
        SectionSpacer()

        SectionHeader(icon = Icons.Filled.AutoAwesome, title = stringResource(R.string.settings_volume_trigger_section))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.setVolumeTriggerEnabled(!triggerEnabled) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = if (triggerEnabled) LocalAccentColor.current else TextHint)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.settings_enable_trigger), color = if (triggerEnabled) LocalAccentColor.current else TextPrimary, fontSize = 15.sp)
                }
                if (triggerEnabled) Icon(Icons.Filled.Check, null, tint = LocalAccentColor.current, modifier = Modifier.size(20.dp))
            }

            if (triggerEnabled) {
                HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(stringResource(R.string.settings_trigger_threshold, triggerThreshold), color = TextPrimary, fontSize = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Slider(
                        value = triggerThreshold.toFloat(),
                        onValueChange = { viewModel.setVolumeTriggerThreshold(it.toInt()) },
                        valueRange = 10f..100f,
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = LocalAccentColor.current,
                            activeTrackColor = LocalAccentColor.current,
                            inactiveTrackColor = DarkSurfaceVariant
                        )
                    )
                }

                HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(stringResource(R.string.settings_trigger_anim), color = TextPrimary, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    SettingsViewModel.volumeEffectOptions.forEachIndexed { index, nameRes ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setVolumeTriggerAnimType(index) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (triggerAnimType == index) "● ${stringResource(nameRes)}" else "○ ${stringResource(nameRes)}",
                                color = if (triggerAnimType == index) LocalAccentColor.current else TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(stringResource(R.string.settings_particle_color), color = TextPrimary, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsViewModel.triggerColorOptions.forEach { colorValue ->
                            val isSelected = triggerColor == colorValue
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(colorValue))
                                    .border(
                                        width = if (isSelected) 3.dp else 0.dp,
                                        color = if (isSelected) ControlWhite else Color.Transparent,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { viewModel.setVolumeTriggerColor(colorValue) }
                            )
                        }
                    }
                }

                HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(stringResource(R.string.settings_custom_emoji), color = TextPrimary, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(DarkSurfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            if (triggerEmoji.isEmpty()) {
                                Text(stringResource(R.string.settings_emoji_hint), color = TextHint, fontSize = 14.sp)
                            }
                            BasicTextField(
                                value = triggerEmoji,
                                onValueChange = { newVal ->
                                    val filtered = if (newVal.length > 2) newVal.take(2) else newVal
                                    viewModel.setVolumeTriggerEmoji(filtered)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                                singleLine = true
                            )
                        }
                        if (triggerEmoji.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = { viewModel.setVolumeTriggerEmoji("") }) {
                                Text(stringResource(R.string.common_clear), color = ErrorRed, fontSize = 12.sp)
                            }
                        }
                    }
                }

                HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(stringResource(R.string.settings_particle_count, triggerParticleCount), color = TextPrimary, fontSize = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Slider(
                        value = triggerParticleCount.toFloat(),
                        onValueChange = { viewModel.setTriggerParticleCount(it.toInt()) },
                        valueRange = 4f..30f,
                        steps = 25,
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = LocalAccentColor.current,
                            activeTrackColor = LocalAccentColor.current,
                            inactiveTrackColor = DarkSurfaceVariant
                        )
                    )
                }

                HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

                val cooldownSec = triggerCooldownMs / 1000f
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(stringResource(R.string.settings_trigger_cooldown, "%.1f".format(cooldownSec)), color = TextPrimary, fontSize = 14.sp)
                    Text(
                        stringResource(R.string.settings_trigger_cooldown_desc),
                        color = TextHint,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Slider(
                        value = triggerCooldownMs.toFloat(),
                        onValueChange = { viewModel.setTriggerCooldownMs(it.toInt()) },
                        valueRange = 250f..5000f,
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = LocalAccentColor.current,
                            activeTrackColor = LocalAccentColor.current,
                            inactiveTrackColor = DarkSurfaceVariant
                        )
                    )
                }
            }
        }

        SectionSpacer()

        // 播放界面特效（归入音频触发特效分组）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.settings_play_effects), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                Text(
                    stringResource(R.string.settings_play_effects_desc),
                    color = TextHint,
                    fontSize = 12.sp
                )
            }
            Switch(
                checked = playEffectsEnabled,
                onCheckedChange = {
                    viewModel.setPlayEffectsEnabled(it)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = LocalAccentColor.current,
                    checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f),
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = DarkSurfaceVariant
                )
            )
        }

        SectionSpacer()

        SectionHeader(icon = Icons.Filled.Vibration, title = stringResource(R.string.settings_haptic_trigger_section))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(stringResource(R.string.settings_haptic_threshold, hapticTriggerThreshold), color = TextPrimary, fontSize = 14.sp)
                Text(stringResource(R.string.settings_haptic_threshold_desc), color = TextHint, fontSize = 11.sp)
                Spacer(Modifier.height(4.dp))
                Slider(
                    value = hapticTriggerThreshold.toFloat(),
                    onValueChange = { viewModel.setHapticTriggerThreshold(it.toInt()) },
                    valueRange = 10f..100f,
                    modifier = Modifier.fillMaxWidth(),
                    colors = SliderDefaults.colors(
                        thumbColor = LocalAccentColor.current,
                        activeTrackColor = LocalAccentColor.current,
                        inactiveTrackColor = DarkSurfaceVariant
                    )
                )
            }
        }

        SectionSpacer()

        SectionHeader(icon = Icons.Filled.AutoAwesome, title = stringResource(R.string.settings_hypnosis_section))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.setHypnosisModeEnabled(!hypnosisEnabled) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_enable_hypnosis), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.Medium))
                    Text(
                        stringResource(R.string.settings_hypnosis_desc),
                        color = TextHint,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = hypnosisEnabled,
                    onCheckedChange = { viewModel.setHypnosisModeEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = LocalAccentColor.current,
                        checkedTrackColor = LocalAccentColor.current.copy(alpha = 0.4f),
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = DarkSurfaceVariant
                    )
                )
            }

            if (hypnosisEnabled) {
                HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(stringResource(R.string.settings_hypnosis_bg), color = TextPrimary, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    HypnosisBgType.entries.forEach { bgType ->
                        val isSelected = bgType.index == hypnosisBgType
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setHypnosisBgType(bgType.index) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isSelected) "● ${stringResource(bgType.labelRes)}" else "○ ${stringResource(bgType.labelRes)}",
                                color = if (isSelected) LocalAccentColor.current else TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  9. 关于
// ═══════════════════════════════════════════════════════════

@Composable
private fun AboutSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    val versionName = remember { currentVersionName(context) }

    SubScreenScaffold(title = stringResource(R.string.category_about), onBack = onBack) {
        SectionHeader(icon = Icons.Filled.Info, title = stringResource(R.string.category_about))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = HairlineBorder
        ) {
            AboutRow(label = stringResource(R.string.settings_version_info), value = "NACRE $versionName")

            HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !checking) {
                        checking = true
                        scope.launch {
                            val msg = withContext(Dispatchers.IO) { checkForUpdate(context) }
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            checking = false
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.settings_check_update), color = TextPrimary, fontSize = 14.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (checking) stringResource(R.string.settings_checking) else versionName, color = TextSecondary, fontSize = 13.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.ChevronRight, null, tint = TextHint, modifier = Modifier.size(18.dp))
                }
            }

            HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

            AboutRow(label = stringResource(R.string.settings_license), value = "Kotlin (Apache 2.0)\nAndroid (Apache 2.0)\nMaterial3 (Apache 2.0)")

            HorizontalDivider(color=if(Ios) TextPrimary.copy(.12f) else DarkSurfaceVariant.copy(.5f),
                thickness=if(Ios) .5.dp else 1.dp,modifier=Modifier.padding(start=16.dp,end=if(Ios) 0.dp else 16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL)))
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.profile_github), color = TextPrimary, fontSize = 14.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Jiaozi258/NACRE", color = TextSecondary, fontSize = 13.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.ChevronRight, null, tint = TextHint, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/** 读取当前安装版本名，失败时读取构建版本。 */
private fun currentVersionName(context: android.content.Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
        .getOrNull() ?: com.asmrhelper.BuildConfig.VERSION_NAME

/** 拉取 GitHub latest release 的 tag 与本地版本对比，返回展示给用户的提示文案。 */
private fun checkForUpdate(context: android.content.Context): String {
    return try {
        val conn = (URL("https://api.github.com/repos/Jiaozi258/NACRE/releases/latest")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "NACRE")
        }
        try {
            val code = conn.responseCode
            if (code == 404) return context.getString(R.string.settings_update_none)
            if (code !in 200..299) return context.getString(R.string.settings_update_failed_http, code)
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"")
                .find(body)?.groupValues?.get(1)
                ?: return context.getString(R.string.settings_update_not_found)
            val latest = tag.trim().removePrefix("v")
            val current = (context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.0.0")
                .trim().removePrefix("v")
            if (compareVersions(latest, current) > 0) context.getString(R.string.settings_update_new, latest) else context.getString(R.string.settings_update_latest)
        } finally {
            conn.disconnect()
        }
    } catch (e: Exception) {
        context.getString(R.string.settings_update_failed, e.message ?: context.getString(R.string.common_network_error))
    }
}

/** 简单语义化版本比较：a > b 返回正数，a == b 返回 0，a < b 返回负数。
 *  忽略前导 v/V 与非数字后缀（如 "0.1-beta"），按数字段逐段比较。 */
private fun compareVersions(a: String, b: String): Int {
    val pa = parseVersion(a)
    val pb = parseVersion(b)
    for (i in 0 until maxOf(pa.size, pb.size)) {
        val x = pa.getOrElse(i) { 0 }
        val y = pb.getOrElse(i) { 0 }
        if (x != y) return x - y
    }
    return 0
}

/** 把版本串拆成数字段：去前导 v、每段只取前导数字（忽略 -beta 等后缀）。 */
private fun parseVersion(v: String): List<Int> =
    v.trim().removePrefix("v").removePrefix("V")
        .split(".")
        .map { seg -> seg.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }

// ── 辅助组件 ──────────────────────────────────────────────

@Composable
private fun SettingsEntryRow(
    icon: ImageVector,
    @StringRes titleRes: Int,
    @StringRes subtitleRes: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(if (Ios) 34.dp else 40.dp)
                .clip(RoundedCornerShape(if (Ios) 10.dp else 12.dp))
                .background(if (Ios) LocalAccentColor.current.copy(.18f) else DarkSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = LocalAccentColor.current, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(titleRes), color = TextPrimary, fontSize = 16.sp, fontWeight = themeWeight(FontWeight.Medium))
            Text(stringResource(subtitleRes), color = TextHint, fontSize = 12.sp)
        }
        Icon(Icons.Filled.ChevronRight, null, tint = TextHint)
    }
}

@Composable
private fun SettingsSegments(labels:List<String>,active:Int,select:(Int)->Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(TextPrimary.copy(.08f)).padding(3.dp)) {
        labels.forEachIndexed { index,label ->
            val selected=active==index
            Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                .background(if(selected) DarkSurface else Color.Transparent)
                .selectable(selected,role=androidx.compose.ui.semantics.Role.RadioButton) { select(index) }
                .heightIn(min=40.dp).padding(horizontal=3.dp,vertical=5.dp),contentAlignment=Alignment.Center) {
                Text(label,fontSize=14.sp,lineHeight=17.sp,textAlign=TextAlign.Center,
                    fontWeight=if(selected) FontWeight.SemiBold else FontWeight.Normal,color=TextPrimary)
            }
        }
    }
}

@Composable
private fun SettingsChoice(label:String, options:List<String>, active:Int, modifier:Modifier=Modifier, select:(Int)->Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clickable { expanded=!expanded }.heightIn(min=48.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Text(label,Modifier.weight(1f),color=TextPrimary,fontSize=16.sp)
            Text(options.getOrNull(active).orEmpty(),Modifier.padding(start=6.dp),fontSize=14.sp,color=TextSecondary)
            Icon(if(expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.UnfoldMore,null,
                Modifier.padding(start=6.dp).size(17.dp),tint=TextSecondary)
        }
        if (expanded) options.forEachIndexed { i,option ->
            HorizontalDivider(thickness=.5.dp,color=TextPrimary.copy(.1f))
            Row(Modifier.fillMaxWidth().selectable(i==active,role=androidx.compose.ui.semantics.Role.RadioButton) {
                expanded=false; select(i)
            }.heightIn(min=46.dp),verticalAlignment=Alignment.CenterVertically) {
                Text(option,Modifier.weight(1f),color=TextPrimary,fontSize=15.sp)
                if(i==active) Icon(Icons.Filled.Check,null,Modifier.size(20.dp),tint=LocalAccentColor.current)
            }
        }
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    if (Ios) {
        Text(title,Modifier.padding(start=30.dp,end=22.dp,top=18.dp,bottom=4.dp),
            color=TextSecondary,fontSize=13.sp,fontWeight=FontWeight.Medium)
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = LocalAccentColor.current, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, color = LocalAccentColor.current, fontSize = 13.sp, fontWeight = themeWeight(FontWeight.Bold))
    }
}

@Composable
private fun SectionSpacer() {
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextPrimary, fontSize = 14.sp)
        Text(value, color = TextSecondary, fontSize = 13.sp, lineHeight = 20.sp)
    }
}

@Composable
private fun MusicInteractionSettings() {
    val studio = com.asmrhelper.ui.studio.LocalStudio.current
    SectionHeader(icon = Icons.Filled.MusicNote, title = stringResource(R.string.music_interaction))
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = DarkSurface), border = HairlineBorder) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(stringResource(R.string.lyrics_entry), color = TextPrimary)
            listOf("swipe" to R.string.lyrics_swipe, "tap" to R.string.lyrics_cover,
                "both" to R.string.lyrics_both).forEach { (key, label) ->
                val selected = studio.lyricsEntry == key
                Row(Modifier.fillMaxWidth().selectable(selected, role = androidx.compose.ui.semantics.Role.RadioButton) {
                    studio.changeLyricsEntry(key)
                }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!Ios) androidx.compose.material3.RadioButton(selected, onClick = null)
                    Text(stringResource(label), Modifier.weight(1f).padding(start=if(Ios) 0.dp else 12.dp),color=if(Ios) TextPrimary else TextSecondary)
                    if (Ios && selected) Icon(Icons.Filled.Check,null,Modifier.size(20.dp),tint=LocalAccentColor.current)
                }
            }
            HorizontalDivider(color = DarkSurfaceVariant)
            Text(stringResource(R.string.music_collapse), Modifier.padding(top = 14.dp), color = TextPrimary)
            if (Ios) {
                val delays=listOf(2,3,5,10,0)
                Spacer(Modifier.height(9.dp))
                SettingsSegments(delays.map { if (it==0) stringResource(R.string.music_never)
                    else stringResource(R.string.music_seconds,it) },delays.indexOf(studio.collapseSeconds)) {
                    studio.changeCollapse(delays[it])
                }
            } else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                listOf(2, 3, 5, 10, 0).forEach { seconds ->
                    val selected = studio.collapseSeconds == seconds
                    TextButton({ studio.changeCollapse(seconds) }) {
                        Text((if (selected) "✓ " else "") + if (seconds == 0) stringResource(R.string.music_never)
                            else stringResource(R.string.music_seconds, seconds),
                            color = if (selected) LocalAccentColor.current else TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenAwakeSettings() {
    val studio = com.asmrhelper.ui.studio.LocalStudio.current
    SectionHeader(icon = Icons.Filled.MusicNote, title = stringResource(R.string.awake_title))
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = DarkSurface), border = HairlineBorder) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            listOf(AwakePage.MUSIC to R.string.awake_music, AwakePage.LYRICS to R.string.awake_lyrics,
                AwakePage.IMMERSIVE to R.string.awake_immersive,
                AwakePage.PURE to R.string.awake_pure, AwakePage.ASMR to R.string.awake_asmr
            ).forEach { (page, label) ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(label), Modifier.weight(1f), color = TextPrimary)
                    Switch(checked = page.enabled(studio.awakePages), onCheckedChange = { studio.changeAwake(page, it) })
                }
            }
            Text(stringResource(R.string.awake_hint), color = TextHint, fontSize = 12.sp)
        }
    }
}

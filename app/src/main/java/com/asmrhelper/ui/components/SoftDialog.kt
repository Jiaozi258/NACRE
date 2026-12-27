package com.asmrhelper.ui.components
import androidx.compose.foundation.gestures.*

import com.asmrhelper.ui.studio.KeepScreenOn
import com.asmrhelper.ui.studio.LocalDialogAwake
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmrhelper.ui.theme.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.graphicsLayer
import com.asmrhelper.ui.theme.AppWindow as Dialog
import androidx.compose.ui.window.DialogProperties

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SoftDialog(
    close: () -> Unit, sheet: Boolean, modifier: Modifier,
    icon: @Composable (() -> Unit)?, title: @Composable (() -> Unit)?, body: @Composable (() -> Unit)?,
    dismiss: @Composable (() -> Unit)?, confirm: @Composable () -> Unit,
    scroll: Boolean, properties: DialogProperties
) {
    CompositionLocalProvider(LocalAppColors provides (if (Ios || Illustrated) LocalThemeColors.current else LocalAppColors.current),
        LocalAccentColor provides (if (Ios || Illustrated) LocalThemeAccent.current else LocalAccentColor.current)) {
        Dialog(onDismissRequest = close, properties = DialogProperties(
            dismissOnBackPress = properties.dismissOnBackPress,
            dismissOnClickOutside = properties.dismissOnClickOutside,
            securePolicy = properties.securePolicy,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = if (sheet) false else properties.decorFitsSystemWindows
        )) {
            KeepScreenOn(LocalDialogAwake.current)
            val ios = Ios
            val quiet = LowMotion || Illustrated || ios
            var pull by remember { mutableFloatStateOf(0f) }
            var holding by remember { mutableStateOf(false) }
            val offset by animateFloatAsState(pull,if (holding || LowMotion) snap() else spring(.76f,450f),label="sheet pull")
            val threshold = with(androidx.compose.ui.platform.LocalDensity.current) { 48.dp.toPx() }
            val show = remember { Animatable(if (quiet) 1f else 0f) }
            LaunchedEffect(Unit) { show.animateTo(1f, tween(if (quiet) 0 else if (sheet) 260 else 170)) }
            Box(Modifier.fillMaxSize()) {
                if (properties.dismissOnClickOutside) Box(Modifier.matchParentSize().clickable(remember { MutableInteractionSource() }, null, onClick = close))
                BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime))
                    .padding(horizontal=if(sheet) 10.dp else 24.dp,vertical=if(sheet) 8.dp else 14.dp),
                    contentAlignment = if (sheet) Alignment.BottomCenter else Alignment.Center) {
                val compact = maxHeight < 440.dp
                val side = if (compact) 14.dp else if (ios) 19.dp else 22.dp
                Column(modifier.widthIn(max = if (sheet) 560.dp else 440.dp).fillMaxWidth()
                    .heightIn(max=maxHeight)
                    .graphicsLayer {
                        alpha = show.value
                        translationY = offset + (1 - show.value) * if (sheet) size.height * 0.42f else 12.dp.toPx()
                    }.themeEntrance(sheet).panel(28.dp, 5.dp, opaque = true).clip(themeShape(28.dp))
                    .padding(horizontal=side,vertical=if (compact) 6.dp else if (sheet) 12.dp else 18.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else if (ios) 8.dp else 12.dp)) {
                    if (sheet && ios) Box(Modifier.fillMaxWidth().height(if (compact) 14.dp else 22.dp)
                        .draggable(rememberDraggableState { pull=(pull+it).coerceAtLeast(0f) },
                            Orientation.Vertical,enabled=properties.dismissOnClickOutside,
                            onDragStarted={holding=true},onDragStopped={speed->
                                holding=false
                                if (pull>=threshold || (pull>threshold/4 && speed>threshold*8)) close()
                                pull=0f
                            }),contentAlignment=Alignment.Center) {
                        Box(Modifier.size(38.dp,4.dp).background(TextPrimary.copy(.32f),CircleShape))
                    } else if (sheet) Box(Modifier.align(Alignment.CenterHorizontally).size(42.dp, 5.dp)
                        .background(TextHint.copy(alpha = 0.32f), CircleShape))
                    icon?.let { Box(Modifier.align(Alignment.CenterHorizontally)) { it() } }
                    title?.let { ProvideTextStyle(MaterialTheme.typography.titleLarge) { it() } }
                    body?.let {
                        val scroller = rememberScrollState()
                        Box(Modifier.weight(1f, fill=false).fillMaxWidth()
                            .then(if (scroll) Modifier.verticalScroll(scroller)
                                .padding(bottom=if(sheet) 16.dp else 4.dp) else Modifier)) {
                            ProvideTextStyle(MaterialTheme.typography.bodyMedium) { it() }
                        }
                    }
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(8.dp,Alignment.End)) {
                        dismiss?.invoke()
                        confirm()
                    }
                }
                }
            }
        }
    }
}

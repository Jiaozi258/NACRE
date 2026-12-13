package com.asmrhelper.ui.components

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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun SoftDialog(
    close: () -> Unit, sheet: Boolean, modifier: Modifier,
    icon: @Composable (() -> Unit)?, title: @Composable (() -> Unit)?, body: @Composable (() -> Unit)?,
    dismiss: @Composable (() -> Unit)?, confirm: @Composable () -> Unit,
    scroll: Boolean
) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val quiet = LowMotion
        val show = remember { Animatable(if (quiet) 1f else 0f) }
        LaunchedEffect(Unit) { show.animateTo(1f, tween(if (quiet) 0 else if (sheet) 260 else 170)) }
        Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
            contentAlignment = if (sheet) Alignment.BottomCenter else Alignment.Center) {
            Box(Modifier.matchParentSize().clickable(remember { MutableInteractionSource() }, null, onClick = close))
            Column(modifier.widthIn(max = if (sheet) 560.dp else 440.dp).fillMaxWidth()
                .padding(horizontal = if (sheet) 10.dp else 24.dp, vertical = 14.dp)
                .graphicsLayer {
                    alpha = show.value
                    translationY = (1 - show.value) * if (sheet) size.height * 0.42f else 12.dp.toPx()
                }.reliefSurface(28.dp, 5.dp).clip(RoundedCornerShape(28.dp))
                .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (sheet) Box(Modifier.align(Alignment.CenterHorizontally).size(42.dp, 5.dp)
                    .background(TextHint.copy(alpha = 0.32f), CircleShape))
                icon?.let { Box(Modifier.align(Alignment.CenterHorizontally)) { it() } }
                title?.let { ProvideTextStyle(MaterialTheme.typography.titleLarge) { it() } }
                body?.let {
                    Box(Modifier.weight(1f, fill = false).fillMaxWidth()
                        .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium) { it() }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically) {
                    dismiss?.invoke()
                    Spacer(Modifier.width(8.dp))
                    confirm()
                }
            }
        }
    }
}

package com.asmrhelper.ui.components
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.foundation.layout.*

import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.layout.*
import com.asmrhelper.ui.theme.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.asmrhelper.R
import com.asmrhelper.ui.theme.FrostedContent
import com.asmrhelper.ui.theme.FrostedSurface
import com.asmrhelper.ui.theme.TextHint
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary

data class MenuItem(
    val id: String,
    val label: String
)

@Composable
fun AsmrDropdownMenu(
    items: List<MenuItem>,
    onItemClick: (MenuItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val largeText = LocalDensity.current.fontScale > 1.25f

    if (Ios) {
        Box(modifier.padding(end=14.dp,top=6.dp)) {
            PearlIcon(Icons.Filled.MoreHoriz,stringResource(R.string.menu_title),{ expanded=true })
        }
        if (expanded) PlayerMenuWindow({expanded=false}, asmr=true) {
            Column {
                items.filterNot { it.id=="settings" }.forEach { item ->
                    Row(Modifier.fillMaxWidth().clickable { expanded=false;onItemClick(item) }
                        .heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically) {
                        Text(item.label,Modifier.weight(1f),color=TextPrimary)
                        Icon(Icons.Filled.ChevronRight,null,tint=TextSecondary,modifier=Modifier.size(18.dp))
                    }
                }
            }
        }
        return
    }
    if (Styled) {
        Box(modifier.padding(end = 14.dp, top = 6.dp)) {
            IconButton(onClick = { expanded = true }) {
                Icon(Icons.Filled.MoreHoriz, stringResource(R.string.menu_title), tint = TextPrimary)
            }
            if (expanded) Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, with(LocalDensity.current) { 46.dp.roundToPx() }),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true)
            ) {
                val height = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
                val quiet = LowMotion || Illustrated
                val reveal = remember { Animatable(if (quiet) 1f else 0f) }
                LaunchedEffect(Unit) { reveal.animateTo(1f, tween(if (quiet) 0 else 165)) }
                Column(Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(1f, 0f)
                    alpha = reveal.value
                    scaleX = .93f + reveal.value * .07f
                    scaleY = scaleX
                }.width(if (largeText) 250.dp else 174.dp).heightIn(max = (height - 110).coerceAtLeast(100).dp)
                    .padding(8.dp).themeEntrance().panel(opaque = true).verticalScroll(rememberScrollState()).padding(6.dp)) {
                    items.forEach { item ->
                        val icon = when (item.id) {
                            "library" -> Icons.Filled.LibraryMusic
                            "playlist" -> Icons.AutoMirrored.Filled.QueueMusic
                            "slideshow" -> Icons.Filled.Slideshow
                            "background" -> Icons.Filled.Image
                            "trigger_pad" -> Icons.Filled.GraphicEq
                            "sleep_journal" -> Icons.Filled.Bedtime
                            else -> Icons.Filled.Settings
                        }
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .clickable { expanded = false; onItemClick(item) }.heightIn(min = 48.dp).padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, null, tint = LocalThemeAccent.current, modifier = Modifier.size(21.dp))
                            Text(item.label, Modifier.padding(start = 8.dp), color = LocalThemeColors.current.textPrimary)
                        }
                    }
                }
            }
        }
        return
    }
    Box(modifier = modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.menu_title),
                tint = TextPrimary
            )
        }
    }

    if (expanded) {
        Popup(
            alignment = Alignment.TopEnd,
            onDismissRequest = { expanded = false },
            properties = PopupProperties(focusable = true)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { expanded = false },
                contentAlignment = Alignment.TopEnd
            ) {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + slideInVertically { -it / 4 },
                    exit = fadeOut() + slideOutVertically { -it / 4 }
                ) {
                    FrostedContent {
                        Column(
                            modifier = Modifier
                                .width(if (largeText) 200.dp else 136.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(FrostedSurface)
                                .verticalScroll(rememberScrollState())
                                .padding(4.dp)
                        ) {
                        // Header row with title
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.menu_title),
                                color = TextHint,
                                style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        items.forEachIndexed { index, item ->
                            Text(
                                text = item.label,
                                color = TextPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expanded = false
                                        onItemClick(item)
                                    }
                                    .padding(horizontal = 7.dp, vertical = 12.dp)
                            )
                            if (index < items.lastIndex) {
                                HorizontalDivider(color = TextSecondary.copy(alpha = 0.2f))
                            }
                        }
                        }
                    }
                }
            }
        }
    }
}

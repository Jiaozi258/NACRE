package com.asmrhelper.ui.play
import com.asmrhelper.ui.components.MotionIcon as Icon
import com.asmrhelper.ui.components.MotionButton as IconButton

import com.asmrhelper.ui.studio.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmrhelper.R
import com.asmrhelper.ui.theme.*

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.text.style.TextAlign
import com.asmrhelper.ui.components.MusicPearl as PearlIcon

@Composable
internal fun MusicShortcuts(timer: () -> Unit, quality: () -> Unit, effects: () -> Unit, share: () -> Unit,
                            toolbox: () -> Unit, info: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        val actions = listOf(
            Triple(Icons.Filled.Timer, R.string.menu_timer, timer),
            Triple(Icons.Filled.HighQuality, R.string.menu_quality, quality),
            Triple(Icons.Filled.GraphicEq, R.string.menu_effects, effects),
            Triple(Icons.Filled.Share, R.string.menu_share, share),
            Triple(Icons.Filled.Build, R.string.menu_toolbox, toolbox),
            Triple(Icons.Filled.Info, R.string.menu_song_info, info)
        )
        val pinned = layoutOrder(LocalStudio.current.musicOrder,true).filter { it.second }
        if (Ios) {
            // Labels wrap without removing hit targets on small screens or enlarged text.
            val fontScale=androidx.compose.ui.platform.LocalDensity.current.fontScale
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val columns=when {
                    maxWidth.value/fontScale < 215f -> 2
                    maxWidth.value/fontScale < 300f || pinned.size>4 -> if (pinned.size==4) 2 else 3
                    else -> 4
                }
                Column {
                    pinned.chunked(columns).forEach { group ->
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            group.forEach { (id,_) ->
                                val (icon,name,action)=actions[id]
                                Column(Modifier.weight(1f).clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                                    .clickable(onClick=action).padding(vertical=8.dp),
                                    horizontalAlignment=Alignment.CenterHorizontally) {
                                    Box(Modifier.size(42.dp).iosGlass(21.dp,inset=true),contentAlignment=Alignment.Center) {
                                        Icon(icon,null,Modifier.size(21.dp),tint=TextPrimary)
                                    }
                                    Text(stringResource(name),Modifier.padding(top=6.dp),fontSize=12.sp,
                                        lineHeight=16.sp,textAlign=TextAlign.Center,color=TextPrimary)
                                }
                            }
                        }
                    }
                    if (pinned.isNotEmpty()) HorizontalDivider(Modifier.padding(vertical=6.dp),
                        thickness=.5.dp,color=TextPrimary.copy(.16f))
                }
            }
            return@Column
        }
        pinned.chunked(if (pinned.size > 4) 3 else 4).forEach { group ->
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                group.forEach { (id,_) ->
                    val (icon,name,action) = actions[id]
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (Styled) PearlIcon(icon, stringResource(name), action)
                        else IconButton(onClick=action) { Icon(icon,stringResource(name),tint=TextPrimary) }
                        Text(stringResource(name), Modifier.padding(top = 9.dp), fontSize = 12.sp,
                            textAlign = TextAlign.Center, color = TextSecondary)
                    }
                }
            }
        }
    }
}

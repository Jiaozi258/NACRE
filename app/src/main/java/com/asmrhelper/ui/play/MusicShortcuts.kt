package com.asmrhelper.ui.play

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
import com.asmrhelper.ui.components.PearlIcon

@Composable
internal fun MusicShortcuts(timer: () -> Unit, quality: () -> Unit, effects: () -> Unit, share: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        val actions = listOf(
            Triple(Icons.Filled.Timer, R.string.menu_timer, timer),
            Triple(Icons.Filled.HighQuality, R.string.menu_quality, quality),
            Triple(Icons.Filled.GraphicEq, R.string.menu_effects, effects),
            Triple(Icons.Filled.Share, R.string.menu_share, share)
        )
        layoutOrder(LocalStudio.current.musicOrder,true).filter { it.second }.forEach { (id,_) ->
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

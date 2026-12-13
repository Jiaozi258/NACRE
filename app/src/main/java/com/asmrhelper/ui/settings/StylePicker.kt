package com.asmrhelper.ui.settings

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmrhelper.R
import com.asmrhelper.ui.theme.*

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.asmrhelper.ui.components.AppSwitch

@Composable
internal fun StylePicker() {
    val look = LocalAppearance.current
    val active = Soft
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
        Text(stringResource(R.string.ui_style), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Row(Modifier.padding(vertical = 18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(false, true).forEach { soft ->
                val selected = soft == active
                val accent = if (soft) Iris else Color(0xFF9F8DFF)
                val shape = RoundedCornerShape(20.dp)
                Column(Modifier.weight(1f).softSurface(20.dp)
                    .clip(shape).background(if (soft) Pearl else Color(0xFF242533))
                    .then(if (selected) Modifier.border(2.dp, LocalAccentColor.current, shape) else Modifier)
                    .selectable(selected, role = Role.RadioButton) { look.useSoft(soft) }.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    val ink = if (soft) Color(0xFF343D4D) else Color.White
                    Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.RadioButtonChecked, null, Modifier.size(14.dp), accent)
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Filled.MoreHoriz, null, tint = ink)
                    }
                    Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.SkipPrevious, null, Modifier.size(16.dp), ink)
                        Box(Modifier.size(38.dp).then(if (soft) Modifier.reliefSurface(19.dp, 3.dp)
                            else Modifier.background(accent, CircleShape)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.PlayArrow, null, tint = if (soft) accent else ink)
                        }
                        Icon(Icons.Filled.SkipNext, null, Modifier.size(16.dp), ink)
                    }
                    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp).height(4.dp)
                        .then(if (soft) Modifier.reliefSurface(2.dp, 1.dp, true) else Modifier.background(ink.copy(0.2f)))) {
                        Box(Modifier.fillMaxWidth(.58f).fillMaxHeight().background(accent, CircleShape))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (selected) Icon(Icons.Filled.CheckCircle, null, Modifier.size(20.dp), accent)
                        Text(stringResource(if (soft) R.string.ui_pearl else R.string.ui_classic),
                            Modifier.padding(4.dp), color = ink, fontSize = 14.sp)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.ui_motion), Modifier.weight(1f), color = TextPrimary)
            AppSwitch(look.reduced, look::reduce)
        }
    }
}

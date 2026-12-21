package com.asmrhelper.ui.play

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmrhelper.ui.theme.*
import com.asmrhelper.R

@Composable
internal fun PlayerChoice(key: String, label: Int) {
    val parts = stringResource(label).split('|')
    val opts = LocalAppearance.current.motion
    val picked = opts[key]
    val outline = themeShape(14.dp)
    val accent = LocalAccentColor.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp)) {
        Text(parts.first(), color = TextPrimary, fontSize = 14.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            parts.drop(1).forEachIndexed { i, value ->
                val chosen = picked == i
                Text((if (chosen) "✓ " else "") + value, color = if(chosen) accent else TextSecondary, fontSize = 13.sp,
                    modifier = Modifier.clip(outline).background(if(chosen) accent.copy(.12f) else DarkSurface)
                        .selectable(chosen, role = Role.RadioButton) { opts[key] = i }
                        .padding(horizontal = 13.dp, vertical = 11.dp))
            }
        }
    }
}

@Composable
internal fun CoverOptions() {
    PlayerChoice("cover_form", R.string.option_cover)
    if (LocalAppearance.current.motion["cover_form"] == 2) PlayerChoice("disc_seek", R.string.option_seek)
    PlayerChoice("cover_light", R.string.cover_light)
}

@Composable
internal fun SpectrumOptions() {
    when (LocalAppearance.current.spectrumStyle) {
        1 -> PlayerChoice("weave", R.string.option_weave)
        4 -> PlayerChoice("mirror", R.string.option_mirror)
        0,5 -> PlayerChoice("spread", R.string.option_spread)
    }
    PlayerChoice("music_layer", R.string.option_music_layer)
    PlayerChoice("asmr_layer", R.string.option_asmr_layer)
    PlayerChoice("response", R.string.option_speed)
    PlayerChoice("intensity", R.string.option_strength)
    PlayerChoice("visibility", R.string.option_opacity)
    PlayerChoice("viz_color", R.string.option_color)
}

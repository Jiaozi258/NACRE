package com.asmrhelper.ui.play

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmrhelper.R
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.LowMotion
import com.asmrhelper.ui.theme.TextSecondary

// Indexed by the stored tool ID, independent of row, visibility and user order.
private val glyphs = intArrayOf(
    R.drawable.ic_asmr_ambient, R.drawable.ic_asmr_breath, R.drawable.ic_asmr_stereo,
    R.drawable.ic_asmr_noise, R.drawable.ic_asmr_space, R.drawable.ic_asmr_haptic,
    R.drawable.ic_asmr_games, R.drawable.ic_asmr_scene, R.drawable.ic_asmr_bookmark,
    R.drawable.ic_asmr_fade, R.drawable.ic_asmr_forward
)

@Composable
internal fun AsmrTool(
    id: Int, label: String, active: Boolean?, modifier: Modifier, onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val down by interaction.collectIsPressedAsState()
    val quiet = LowMotion
    val press by animateFloatAsState(if (down) 1f else 0f,
        if (quiet) snap() else tween(if (down) 65 else 135), label = "tool press")
    val on by animateFloatAsState(if (active == true) 1f else 0f,
        if (quiet) snap() else tween(155), label = "tool state")
    val accent = LocalAccentColor.current
    val ink = lerp(TextSecondary, accent, on)
    Layout(
        content = {
            Icon(painterResource(glyphs[id]), null, Modifier.size(16.dp), tint = ink)
            Text(label, color = ink, fontWeight = FontWeight.Medium, fontSize = 12.sp,
                lineHeight = 16.sp, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
        },
        modifier = modifier.semantics { if (active != null) selected = active }
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .graphicsLayer {
                scaleX = if (quiet) 1f else 1f - .04f * press
                scaleY = scaleX
                alpha = 1f - .22f * press
            }
            .drawWithContent {
                drawContent()
                if (on > 0f) {
                    val length = 13.dp.toPx() * on
                    drawRoundRect(accent, Offset((size.width - length) / 2, size.height - 6.dp.toPx()),
                        Size(length, 2.dp.toPx()), CornerRadius(1.dp.toPx()), alpha = on)
                }
            }
    ) { items, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val icon = items[0].measure(loose)
        val text = items[1].measure(loose)
        val width = constraints.maxWidth
        val gap = 4.dp.roundToPx()
        val stack = stackToolLabel(width, icon.width, text.width, gap)
        val contentHeight = if (stack) icon.height + gap / 2 + text.height else maxOf(icon.height, text.height)
        val height = maxOf(50.dp.roundToPx(), contentHeight + 20.dp.roundToPx())
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            val mid = height / 2 - 1.dp.roundToPx()
            val start = (width - icon.width - gap - text.width) / 2
            if (stack) {
                val top = mid - contentHeight / 2
                icon.placeRelative((width - icon.width) / 2, top)
                text.placeRelative((width - text.width) / 2, top + icon.height + gap / 2)
            } else {
                icon.placeRelative(start, mid - icon.height / 2)
                text.placeRelative(start + icon.width + gap, mid - text.height / 2)
            }
        }
    }
}

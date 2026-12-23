package com.asmrhelper.ui.components

import com.asmrhelper.ui.theme.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.asmrhelper.R
import com.asmrhelper.ui.theme.ControlWhite
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.pressScale

@Composable
fun PlayPauseButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val description = if (isPlaying) stringResource(R.string.play_pause) else stringResource(R.string.play_play)
    if (Styled) {
        PearlIcon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, description, onClick, modifier, true)
        return
    }
    val onClickAction = onClick
    Box(
        modifier = modifier
            .size(96.dp)
            .background(LocalAccentColor.current, CircleShape)
            .semantics {
                role = Role.Button
                contentDescription = description
                onClick(label = description) { onClickAction(); true }
            }
            .pressScale { onClick() },
        contentAlignment = Alignment.Center
    ) {
        TransportGlyph(isPlaying, null, ControlWhite, Modifier.size(48.dp))
    }
}

/** Split the triangle along a vertical seam. Only the drawing changes, never the hit area. */
@Composable
internal fun TransportGlyph(playing: Boolean, label: String?, tint: Color, modifier: Modifier) {
    val progress by animateFloatAsState(if (playing) 1f else 0f,
        if (LowMotion) snap() else tween(145), label = "play pause")
    val path = remember { Path() }
    Canvas(if (label == null) modifier else modifier.semantics { contentDescription = label }) {
        val t = progress
        val seamHeight = 7f * 7f / 11f * (1f - t) + 7f * t
        path.reset()
        path.moveTo(8f - 2f * t, 5f)
        if (t == 0f) {
            path.lineTo(19f, 12f)
        } else {
            path.lineTo(12f - 2f * t, 12f - seamHeight)
            path.lineTo(12f - 2f * t, 12f + seamHeight)
        }
        path.lineTo(8f - 2f * t, 19f)
        path.close()
        if (t > 0f) {
            path.moveTo(12f + 2f * t, 12f - seamHeight)
            path.lineTo(19f - t, 12f - 7f * t)
            path.lineTo(19f - t, 12f + 7f * t)
            path.lineTo(12f + 2f * t, 12f + seamHeight)
            path.close()
        }
        scale(size.minDimension / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(path, tint)
        }
    }
}

package com.asmrhelper.ui.components
import com.asmrhelper.ui.components.MusicPearl as PearlIcon

import androidx.compose.foundation.layout.*
import com.asmrhelper.ui.theme.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import com.asmrhelper.ui.components.MotionIcon as Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.asmrhelper.R
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.pressScale
import com.asmrhelper.ui.theme.DarkSurface
import com.asmrhelper.ui.theme.DarkSurfaceVariant
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary

@Composable
fun MiniPlayer(
    title: String,
    isPlaying: Boolean,
    progress: Float,
    onPlayPause: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (Styled) {
        Row(modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)
            .panel(24.dp).clip(themeShape(24.dp)).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 20.dp)) {
                Text(title.ifEmpty { stringResource(R.string.play_not_playing) }, color = TextPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(4.dp).panel(2.dp, 1.dp, true)) {
                    Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(LocalAccentColor.current))
                }
            }
            PearlIcon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                stringResource(if (isPlaying) R.string.play_pause else R.string.play_play), onPlayPause)
        }
        return
    }
    val bgColor by animateColorAsState(
        targetValue = if (isPlaying) LocalAccentColor.current.copy(alpha = 0.08f) else DarkSurface,
        animationSpec = tween(300)
    )
    val playPauseDescription = if (isPlaying) stringResource(R.string.play_pause) else stringResource(R.string.play_play)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.ifEmpty { stringResource(R.string.play_not_playing) },
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
                style = androidx.compose.material3.MaterialTheme.typography.labelLarge
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = playPauseDescription
                        onClick(label = playPauseDescription) { onPlayPause(); true }
                    }
                    .pressScale { onPlayPause() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Progress bar at top
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .align(Alignment.TopCenter),
            color = LocalAccentColor.current,
            trackColor = DarkSurfaceVariant
        )
    }
}

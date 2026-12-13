package com.asmrhelper.ui.components

import androidx.compose.foundation.basicMarquee
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

/** 先按完整单行测量，再在可用宽度内滚动。切歌时从新标题的开头重新计时。 */
@Composable
fun MarqueeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
) {
    if (text.isEmpty()) return
    key(text) {
        Text(
            text = text.replace('\n', ' ').replace('\r', ' '),
            modifier = modifier.basicMarquee(
                iterations = Int.MAX_VALUE,
                initialDelayMillis = 1600,
                repeatDelayMillis = 1600,
                velocity = 30.dp
            ),
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false
        )
    }
}

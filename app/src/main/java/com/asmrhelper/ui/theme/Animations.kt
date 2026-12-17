package com.asmrhelper.ui.theme

import androidx.compose.material.icons.filled.*
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Apple 风格点按动画：按下时轻微缩小 + 弹性回弹，替代默认水波纹的「生硬」感。
 * 用法：`Modifier.appleClickable { ... }` 直接替换 `Modifier.clickable { ... }`。
 */
@Composable
fun Modifier.appleClickable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    if (LowMotion) return this.clickable(enabled = enabled, onClick = onClick)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) (if (Soft) 0.985f else 0.96f) else 1f,
        animationSpec = if (Illustrated && Style != ThemeStyle.GLASS) tween(Style.duration / 2) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "appleClickScale"
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * Apple 风格弹性按压：按下缩放到 `scale`，松手用 spring 回弹，抬起时触发 `onPress`。
 * 用法：`Modifier.pressScale { onClick() }` 直接替换 `Modifier.clickable { onClick() }`。
 */
@Composable
fun Modifier.pressScale(
    scale: Float = 0.94f,
    onPress: () -> Unit = {}
): Modifier {
    if (LowMotion) return this.clickable(onClick = onPress)
    var pressed by remember { mutableStateOf(false) }
    val currentOnPress by rememberUpdatedState(onPress)
    val animatedScale by animateFloatAsState(
        targetValue = if (pressed) scale else 1f,
        animationSpec = if (Illustrated && Style != ThemeStyle.GLASS) tween(Style.duration / 2) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pressScale"
    )
    return this
        .graphicsLayer { scaleX = animatedScale; scaleY = animatedScale }
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                },
                onTap = { currentOnPress() }
            )
        }
}

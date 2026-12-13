@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.asmrhelper.ui.components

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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmrhelper.ui.theme.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation

@Composable
fun PearlIcon(
    icon: ImageVector, label: String, onClick: () -> Unit,
    modifier: Modifier = Modifier, primary: Boolean = false
) {
    Box(modifier.size(if (primary) 68.dp else 48.dp).softAction(50.dp, onClick = onClick),
        contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = if (primary) LocalAccentColor.current else PearlColors.textPrimary,
            modifier = Modifier.size(if (primary) 36.dp else 23.dp))
    }
}

@Composable
fun AppSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier,
              colors: SwitchColors = SwitchDefaults.colors()) {
    if (!Soft) {
        Switch(checked, onCheckedChange, modifier, colors = colors)
        return
    }
    val x by animateDpAsState(if (checked) 22.dp else 0.dp, tween(if (LowMotion) 0 else 200), label = "switch")
    Box(modifier.then(if (onCheckedChange == null) Modifier else Modifier.toggleable(
        checked, role = Role.Switch, onValueChange = onCheckedChange
    )).size(54.dp, 48.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(54.dp, 32.dp).reliefSurface(20.dp, 3.dp, true).padding(4.dp)) {
            Box(Modifier.offset(x = x).size(24.dp).reliefSurface(14.dp, 2.dp)
                .background(if (checked) LocalAccentColor.current else Pearl, CircleShape))
        }
    }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (Soft) {
        Column(modifier.padding(vertical = 5.dp).reliefSurface(24.dp, 4.dp)
            .clip(RoundedCornerShape(24.dp)), content = content)
    } else Card(modifier = modifier, shape = shape, colors = colors, border = border, content = content)
}

@Composable
fun AppButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape, colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit
) {
    if (Soft) {
        val custom = colors.containerColor
        val ink = when {
            !enabled -> TextHint
            custom == ErrorRed -> ErrorRed
            else -> LocalAccentColor.current
        }
        CompositionLocalProvider(LocalContentColor provides ink) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                Row(modifier.padding(3.dp).softAction(enabled = enabled, onClick = onClick)
                    .defaultMinSize(minHeight = 46.dp).padding(horizontal = 16.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    content = content)
            }
        }
    } else Button(onClick, modifier, enabled, shape, colors, content = content)
}

@Composable
fun AppField(
    value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, textStyle: TextStyle = LocalTextStyle.current,
    label: @Composable (() -> Unit)? = null, placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null, trailingIcon: @Composable (() -> Unit)? = null,
    singleLine: Boolean = false, maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE, minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    shape: Shape = OutlinedTextFieldDefaults.shape, colors: TextFieldColors = OutlinedTextFieldDefaults.colors()
) {
    OutlinedTextField(
        value, onValueChange, modifier.softSurface(16.dp, 4.dp, true), enabled,
        textStyle = textStyle, label = label, placeholder = placeholder, leadingIcon = leadingIcon,
        trailingIcon = trailingIcon, singleLine = singleLine, maxLines = maxLines, minLines = minLines,
        visualTransformation = visualTransformation, shape = if (Soft) RoundedCornerShape(16.dp) else shape,
        colors = if (!Soft) colors else OutlinedTextFieldDefaults.colors(
            focusedBorderColor = LocalAccentColor.current.copy(alpha = 0.35f),
            unfocusedBorderColor = Color.Transparent, focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent, cursorColor = LocalAccentColor.current,
            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
        )
    )
}

@Composable
fun AppMenu(expanded: Boolean, onDismissRequest: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    if (Soft) DropdownMenu(expanded, onDismissRequest, shape = RoundedCornerShape(20.dp),
        containerColor = Pearl, tonalElevation = 0.dp, shadowElevation = 9.dp, content = content)
    else DropdownMenu(expanded, onDismissRequest, content = content)
}

@Composable
fun AppSlider(
    value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f, steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null, colors: SliderColors = SliderDefaults.colors()
) = AppSlider(value, onValueChange, modifier, valueRange, steps, onValueChangeFinished, colors, null, null)

@Composable
fun AppSlider(
    value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f, steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null, colors: SliderColors = SliderDefaults.colors(),
    thumb: (@Composable (SliderState) -> Unit)?, track: (@Composable (SliderState) -> Unit)?
) {
    if (!Soft) {
        if (thumb != null && track != null) {
            Slider(value, onValueChange, modifier, valueRange = valueRange, steps = steps,
                onValueChangeFinished = onValueChangeFinished, colors = colors, thumb = thumb, track = track)
        } else Slider(value, onValueChange, modifier, valueRange = valueRange, steps = steps,
            onValueChangeFinished = onValueChangeFinished, colors = colors)
        return
    }
    val accent = LocalAccentColor.current
    Slider(value, onValueChange, modifier, valueRange = valueRange, steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        thumb = { Box(Modifier.size(16.dp).reliefSurface(12.dp, 2.dp).background(accent, CircleShape)) },
        track = {
            val fraction = ((it.value - valueRange.start) / (valueRange.endInclusive - valueRange.start)
                .coerceAtLeast(0.00001f)).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().height(6.dp).reliefSurface(3.dp, 1.6.dp, true).clip(CircleShape)) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(accent.copy(alpha = 0.86f)))
            }
        })
}

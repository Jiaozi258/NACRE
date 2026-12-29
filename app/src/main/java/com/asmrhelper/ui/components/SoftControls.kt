@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.asmrhelper.ui.components
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.MoreHoriz

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.clickable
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
    if (Ios) {
        val more = icon === Icons.Filled.MoreHoriz || icon === Icons.Filled.Settings || icon === Icons.Filled.Tune
        val surface = if (primary || more) Modifier.themeAction(50.dp,true,false,main=primary,
            control=more,onClick=onClick) else Modifier.clickable(role=Role.Button,onClick=onClick)
        Box(modifier.size(if(primary) 60.dp else 46.dp).then(surface),contentAlignment=Alignment.Center) {
            PearlGlyph(icon,label,TextPrimary,Modifier.size(if(primary) 33.dp else 25.dp))
        }
        return
    }
    if (Illustrated) {
        val button = if (primary || Style == ThemeStyle.GLASS) Modifier.themeAction(
            48.dp, enabled = true, selected = false, control = true, main = primary, onClick = onClick
        ) else Modifier.clickable(role = Role.Button, onClick = onClick)
        val ink = when {
            primary && Style == ThemeStyle.ACID -> Color.Black
            Style == ThemeStyle.GLASS -> if(primary) Color.White else Color(0xFF034E63)
            primary -> LocalThemeAccent.current
            Style == ThemeStyle.VAPOR && TextPrimary.luminance() > .5f -> Style.secondary()
            else -> TextPrimary
        }
        Box(modifier.size(if (primary) 68.dp else 48.dp).then(button), contentAlignment = Alignment.Center) {
            PearlGlyph(icon, label, ink, Modifier.size(if (primary) 36.dp else 25.dp))
        }
        return
    }
    Box(modifier.size(if (primary) 68.dp else 48.dp).softAction(50.dp, onClick = onClick),
        contentAlignment = Alignment.Center) {
        PearlGlyph(icon, label, if (primary) LocalAccentColor.current else LocalThemeColors.current.textPrimary,
            Modifier.size(if (primary) 36.dp else 23.dp))
    }
}

@Composable
private fun PearlGlyph(icon: ImageVector, label: String, tint: Color, modifier: Modifier) {
    if (icon === Icons.Filled.Pause || icon === Icons.Filled.PlayArrow)
        TransportGlyph(icon === Icons.Filled.Pause, label, tint, modifier)
    else Icon(icon, label, modifier, tint)
}

@Composable
fun AppSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier,
              colors: SwitchColors = SwitchDefaults.colors()) {
    if (Ios) {
        val progress by animateFloatAsState(if (checked) 1f else 0f,
            if(LowMotion) snap() else spring(.73f,580f),label="switch travel")
        val track = androidx.compose.ui.graphics.lerp(TextPrimary.copy(.21f),Color(0xFF32C76B),progress.coerceIn(0f,1f))
        Box(modifier.then(if(onCheckedChange==null) Modifier else Modifier.toggleable(
            checked,role=Role.Switch,onValueChange=onCheckedChange)).size(52.dp,48.dp), contentAlignment=Alignment.Center) {
            Box(Modifier.size(51.dp,31.dp).background(track,CircleShape).padding(2.dp)) {
                Box(Modifier.offset { androidx.compose.ui.unit.IntOffset((20.dp.toPx()*progress).toInt(),0) }
                    .size(27.dp).background(Color.White,CircleShape))
            }
        }
        return
    }
    if (!Styled) {
        Switch(checked, onCheckedChange, modifier, colors = colors)
        return
    }
    val x by animateDpAsState(if (checked) 22.dp else 0.dp, tween(Style.motion(LowMotion, 200)), label = "switch")
    Box(modifier.then(if (onCheckedChange == null) Modifier else Modifier.toggleable(
        checked, role = Role.Switch, onValueChange = onCheckedChange
    )).size(54.dp, 48.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(54.dp, 32.dp).panel(20.dp, 3.dp, true).padding(4.dp)) {
            Box(Modifier.offset { androidx.compose.ui.unit.IntOffset(x.roundToPx(), 0) }.size(24.dp).softSurface(14.dp, 2.dp)
                .background(if (checked) LocalAccentColor.current else if (Soft) LocalThemeColors.current.surface else TextHint,
                    if (Illustrated) themeShape(14.dp) else CircleShape))
        }
    }
}

internal val LocalGroupedSettings = staticCompositionLocalOf { false }

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (LocalGroupedSettings.current) {
        Column(modifier.padding(vertical=4.dp).clip(RoundedCornerShape(18.dp))
            .background(DarkSurface.copy(.94f)),content=content)
    } else if (Styled) {
        Column(modifier.padding(vertical = 5.dp).panel(24.dp, 4.dp)
            .clip(themeShape(24.dp)), content = content)
    } else Card(modifier = modifier, shape = shape, colors = colors, border = border, content = content)
}

@Composable
fun AppButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape, colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit
) {
    if (Styled) {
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
        visualTransformation = visualTransformation, shape = if (Styled) themeShape(16.dp) else shape,
        colors = if (!Ios && !Soft) colors else OutlinedTextFieldDefaults.colors(
            focusedBorderColor = LocalAccentColor.current.copy(alpha = 0.35f),
            unfocusedBorderColor = Color.Transparent, focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent, cursorColor = LocalAccentColor.current,
            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
        )
    )
}

@Composable
fun AppMenu(expanded: Boolean, onDismissRequest: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    if (Ios) {
        if (expanded) TrackModal()
        DropdownMenu(expanded,onDismissRequest,shape=RoundedCornerShape(21.dp),
            containerColor=Color.Transparent,tonalElevation=0.dp,shadowElevation=0.dp,
            modifier=Modifier.iosGlass(21.dp,opaque=true).iosTaps(),content=content)
    } else if (Illustrated) DropdownMenu(expanded, onDismissRequest, shape = themeShape(20.dp),
        containerColor = DarkSurface, tonalElevation = 0.dp, shadowElevation = 0.dp,
        modifier = Modifier.themeEntrance().panel(20.dp, opaque = true), content = content)
    else if (Soft) DropdownMenu(expanded, onDismissRequest, shape = RoundedCornerShape(20.dp),
        containerColor = LocalThemeColors.current.surface, tonalElevation = 0.dp, shadowElevation = 9.dp, content = content)
    else DropdownMenu(expanded, onDismissRequest, content = content)
}

@Composable
fun AppSlider(
    value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f, steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null, colors: SliderColors = SliderDefaults.colors(),
    scrubbing: Boolean? = null
) = AppSlider(value, onValueChange, modifier, valueRange, steps, onValueChangeFinished, colors, null, null, scrubbing)

@Composable
fun AppSlider(
    value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f, steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null, colors: SliderColors = SliderDefaults.colors(),
    thumb: (@Composable (SliderState) -> Unit)?, track: (@Composable (SliderState) -> Unit)?,
    scrubbing: Boolean? = null
) {
    if (!Styled) {
        if (thumb != null && track != null) {
            Slider(value, onValueChange, modifier, valueRange = valueRange, steps = steps,
                onValueChangeFinished = onValueChangeFinished, colors = colors, thumb = thumb, track = track)
        } else Slider(value, onValueChange, modifier, valueRange = valueRange, steps = steps,
            onValueChangeFinished = onValueChangeFinished, colors = colors)
        return
    }
    if (Ios && scrubbing != null) {
        val ink = TextPrimary
        val grow = animateFloatAsState(if (scrubbing) 1f else 0f,
            if (LowMotion) snap() else tween(if (scrubbing) 85 else 155), label = "scrub")
        // Slider still handles touch, keyboard, RTL and accessibility. Draw all
        // three shapes on a single axis, independent of thumb layout rounding.
        Slider(value, onValueChange, modifier, valueRange = valueRange, steps = steps,
            onValueChangeFinished = onValueChangeFinished,
            thumb = { Spacer(Modifier.size(11.dp)) },
            track = { state ->
                Canvas(Modifier.fillMaxWidth().height(11.dp)) {
                    val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
                    val f = ((state.value - valueRange.start) /
                        (valueRange.endInclusive - valueRange.start).coerceAtLeast(.00001f)).coerceIn(0f, 1f)
                    val from = center.copy(x = if (rtl) size.width else 0f)
                    val to = center.copy(x = size.width - from.x)
                    val tip = center.copy(x = from.x + (to.x - from.x) * f)
                    val thickness = (4f + grow.value * 1.5f).dp.toPx()
                    drawLine(ink.copy(.22f), from, to, thickness, androidx.compose.ui.graphics.StrokeCap.Round)
                    drawLine(ink, from, tip, thickness, androidx.compose.ui.graphics.StrokeCap.Round)
                    drawCircle(ink, (5.5f + 1.5f * grow.value).dp.toPx(), tip)
                }
            })
        return
    }
    val accent = LocalAccentColor.current
    Slider(value, onValueChange, modifier, valueRange = valueRange, steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        thumb = {
            val thumb = Modifier.size(if(Ios) 21.dp else 16.dp)
            val animated = if (scrubbing == null || LowMotion) thumb else {
                val scale by animateFloatAsState(if (scrubbing) 1.27f else 1f,
                    tween(if (scrubbing) 85 else 155), label = "seek thumb")
                thumb.graphicsLayer { scaleX = scale; scaleY = scale }
            }
            Box(animated
                .then(if(Ios) Modifier else Modifier.softSurface(12.dp, 2.dp)).background(if (Ios && scrubbing==null) Color.White else accent, themeShape(12.dp)))
        },
        track = {
            val fraction = ((it.value - valueRange.start) / (valueRange.endInclusive - valueRange.start)
                .coerceAtLeast(0.00001f)).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().height(if(Ios) 5.dp else 6.dp).then(if(Ios) Modifier.background(TextPrimary.copy(.22f),CircleShape) else Modifier.softSurface(3.dp, 1.6.dp, true)).clip(themeShape(3.dp)).then(if (Illustrated) Modifier.background(TextHint.copy(.25f)) else Modifier)) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(accent.copy(alpha = 0.86f)))
            }
        })
}

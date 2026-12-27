package com.asmrhelper.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.FontFamily

// Keep visible hardware-keyboard focus without drawing a touch target on pointer down.
private object SilentFeedback : androidx.compose.ui.hapticfeedback.HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: androidx.compose.ui.hapticfeedback.HapticFeedbackType) = Unit
}

private object FocusOnly : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): androidx.compose.ui.node.DelegatableNode = object : Modifier.Node(), DrawModifierNode {
        private var focused = false
        override fun onAttach() {
            coroutineScope.launch {
                interactionSource.interactions.collect {
                    if (it is FocusInteraction) {
                        focused = it is FocusInteraction.Focus
                        invalidateDraw()
                    }
                }
            }
        }
        override fun ContentDrawScope.draw() {
            drawContent()
            if (focused) drawRect(Color(0xFF659DFF), style = Stroke(2.dp.toPx()))
        }
    }
    override fun equals(other: Any?) = this === other
    override fun hashCode() = 914
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ASMRHelperTheme(
    preset: ThemePreset = ThemePreset.APPLE_BLUE,
    darkTheme: Boolean = true,
    customFontFamily: FontFamily? = null,
    appearance: Appearance,
    content: @Composable () -> Unit
) {
    val style = appearance.style
    val soft = appearance.soft
    val baseAccent = if (style.illustrated || soft) {
        ThemePreset.entries.getOrNull(appearance.tint)?.accent ?: if (soft) Iris else style.accent()
    } else preset.accent
    val accent = if (soft && darkTheme) androidx.compose.ui.graphics.lerp(baseAccent, Color.White, .5f) else baseAccent
    val appColors = style.colors(darkTheme)

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accent,
            secondary = if (soft) accent else preset.accentVariant,
            background = appColors.background,
            surface = appColors.surface,
            surfaceVariant = appColors.surfaceVariant,
            onPrimary = appColors.controlWhite,
            onSecondary = appColors.controlWhite,
            onBackground = appColors.textPrimary,
            onSurface = appColors.textPrimary,
            onSurfaceVariant = appColors.textSecondary,
            error = appColors.errorRed
        )
    } else {
        lightColorScheme(
            primary = accent,
            secondary = if (soft) accent else preset.accentVariant,
            background = appColors.background,
            surface = appColors.surface,
            surfaceVariant = appColors.surfaceVariant,
            onPrimary = appColors.controlWhite,
            onSecondary = appColors.controlWhite,
            onBackground = appColors.textPrimary,
            onSurface = appColors.textPrimary,
            onSurfaceVariant = appColors.textSecondary,
            error = appColors.errorRed
        )
    }

    val scheme = if (style.illustrated) colorScheme.copy(
        secondary = ThemePreset.entries.getOrNull(appearance.tint)?.accentVariant ?: style.secondary(), tertiary = accent, surfaceTint = appColors.surface,
        primaryContainer = appColors.surfaceVariant, onPrimaryContainer = appColors.textPrimary,
        secondaryContainer = appColors.surfaceVariant, onSecondaryContainer = appColors.textPrimary,
        tertiaryContainer = appColors.surfaceVariant, onTertiaryContainer = appColors.textPrimary,
        surfaceContainerLowest = appColors.background, surfaceContainerLow = appColors.surface,
        surfaceContainer = appColors.surface, surfaceContainerHigh = appColors.surfaceVariant,
        surfaceContainerHighest = appColors.surfaceVariant, outline = appColors.textHint,
        outlineVariant = appColors.textSecondary.copy(alpha = .3f)
    ) else colorScheme
    val corner = style.panelRadius
    val ios = appearance.glass.enabled
    val inter = if (appearance.glass.inter) androidx.compose.runtime.remember { interFamily() } else customFontFamily
    val shapes = if (ios) Shapes(RoundedCornerShape(10.dp), RoundedCornerShape(14.dp),
        RoundedCornerShape(20.dp), RoundedCornerShape(25.dp), RoundedCornerShape(30.dp)) else if (style.illustrated) Shapes(
        RoundedCornerShape((corner / 4).dp), RoundedCornerShape((corner / 2).dp),
        RoundedCornerShape(corner.dp), RoundedCornerShape(corner.dp), RoundedCornerShape(corner.dp)
    ) else Shapes()
    CompositionLocalProvider(
        LocalContentColor provides (if (ios || style.illustrated) appColors.textPrimary else LocalContentColor.current),
        LocalThemeColors provides appColors,
        LocalThemeAccent provides accent,
        LocalAppColors provides appColors,
        LocalAppearance provides appearance,
        LocalAccentColor provides accent
    ) {
        MaterialTheme(
            colorScheme = scheme,
            shapes = shapes,
            typography = if (ios) appTypography(inter) else style.typography(inter),
            content = {
                CompositionLocalProvider(
                    androidx.compose.material3.LocalTextStyle provides MaterialTheme.typography.bodyLarge,
                    androidx.compose.ui.platform.LocalHapticFeedback provides
                        if (ios && !appearance.glass.feedback) SilentFeedback
                        else androidx.compose.ui.platform.LocalHapticFeedback.current,
                    LocalIndication provides FocusOnly,
                    androidx.compose.material3.LocalRippleConfiguration provides null,
                    content = { GlassHost(content) }
                )
            }
        )
    }
}

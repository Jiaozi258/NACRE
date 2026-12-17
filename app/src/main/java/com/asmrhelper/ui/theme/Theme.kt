package com.asmrhelper.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.FontFamily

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
    val accent = if (style.illustrated) style.accent() else if (soft) ThemePreset.entries.getOrNull(appearance.tint)?.accent ?: Iris else preset.accent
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
        secondary = style.secondary(), tertiary = accent, surfaceTint = appColors.surface,
        primaryContainer = appColors.surfaceVariant, onPrimaryContainer = appColors.textPrimary,
        secondaryContainer = appColors.surfaceVariant, onSecondaryContainer = appColors.textPrimary,
        tertiaryContainer = appColors.surfaceVariant, onTertiaryContainer = appColors.textPrimary,
        surfaceContainerLowest = appColors.background, surfaceContainerLow = appColors.surface,
        surfaceContainer = appColors.surface, surfaceContainerHigh = appColors.surfaceVariant,
        surfaceContainerHighest = appColors.surfaceVariant, outline = appColors.textHint,
        outlineVariant = appColors.textSecondary.copy(alpha = .3f)
    ) else colorScheme
    val corner = style.panelRadius
    val shapes = if (style.illustrated) Shapes(
        RoundedCornerShape((corner / 4).dp), RoundedCornerShape((corner / 2).dp),
        RoundedCornerShape(corner.dp), RoundedCornerShape(corner.dp), RoundedCornerShape(corner.dp)
    ) else Shapes()
    CompositionLocalProvider(
        LocalContentColor provides (if (style.illustrated) appColors.textPrimary else LocalContentColor.current),
        LocalThemeColors provides appColors,
        LocalThemeAccent provides accent,
        LocalAppColors provides appColors,
        LocalAppearance provides appearance,
        LocalAccentColor provides accent
    ) {
        MaterialTheme(
            colorScheme = scheme,
            shapes = shapes,
            typography = style.typography(customFontFamily),
            content = content
        )
    }
}

package com.asmrhelper.ui.theme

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
    val soft = appearance.soft
    val accent = if (soft) ThemePreset.entries.getOrNull(appearance.tint)?.accent ?: Iris else preset.accent
    val appColors = if (soft) PearlColors else if (darkTheme) DarkAppColors else LightAppColors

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

    CompositionLocalProvider(
        LocalAppColors provides appColors,
        LocalAppearance provides appearance,
        LocalAccentColor provides accent
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography(customFontFamily),
            content = content
        )
    }
}
